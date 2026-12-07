#!/usr/bin/env python3
"""Baixa TODAS as dependencias do ninja-rpg-api via curl (unico caminho de
rede que funciona neste sandbox: o HttpClient do Maven e o TCP direto do Java
sao bloqueados) e as instala em ~/.m2/repository no layout Maven, para que
`mvn -o test` rode offline.

NENHUMA senha e embutida aqui: o curl usa as variaveis de ambiente
https_proxy/http_proxy (com autenticacao) herdadas do shell.

Uso:
  python3 fetch-deps.py [--project-pom PATH] [--repo PATH] [--base-url URL]
"""
import argparse
import concurrent.futures
import hashlib
import os
import re
import subprocess
import sys
import threading
import xml.etree.ElementTree as ET
from collections import deque

BASE_URL = "https://repo.maven.apache.org/maven2"
LOCAL_REPO = os.path.expanduser("~/.m2/repository")
PROJECT_POM = os.path.expanduser("~/workspace/ninja-rpg/ninja-rpg-api/pom.xml")

# Versoes padrao dos plugins do ciclo de vida do Maven 3.9.9 (super POM),
# usadas quando nenhum pluginManagement as define.
MAVEN_DEFAULT_PLUGIN_VERSIONS = {
    ("org.apache.maven.plugins", "maven-resources-plugin"): "3.3.1",
    ("org.apache.maven.plugins", "maven-compiler-plugin"): "3.11.0",
    ("org.apache.maven.plugins", "maven-surefire-plugin"): "3.0.0",
    ("org.apache.maven.plugins", "maven-jar-plugin"): "3.3.0",
    ("org.apache.maven.plugins", "maven-install-plugin"): "3.1.0",
    ("org.apache.maven.plugins", "maven-clean-plugin"): "3.2.0",
}

# Plugins necessarios ate a fase `test` + spring-boot (seguro p/ `package`).
NEEDED_PLUGINS = [
    ("org.apache.maven.plugins", "maven-resources-plugin"),
    ("org.apache.maven.plugins", "maven-compiler-plugin"),
    ("org.apache.maven.plugins", "maven-surefire-plugin"),
    ("org.springframework.boot", "spring-boot-maven-plugin"),
]

SCOPE_TABLE = {  # (escopo direto, escopo transitivo) -> escopo resultante
    # Tabela oficial do Maven (Dependency Scope): test nao e transitivo.
    "compile": {"compile": "compile", "runtime": "runtime",
                "provided": None, "test": None},
    "provided": {"compile": "provided", "runtime": "provided",
                 "provided": "provided", "test": None},
    "runtime": {"compile": "runtime", "runtime": "runtime",
                "provided": None, "test": None},
    "test": {"compile": "test", "runtime": "test",
             "provided": None, "test": None},
    "system": {"compile": None, "runtime": None, "provided": None, "test": None},
}


def strip(tag):
    return tag.rsplit("}", 1)[-1]


def children(elem, name):
    return [c for c in elem if strip(c.tag) == name]


def child(elem, name):
    if elem is None:
        return None
    for c in elem:
        if strip(c.tag) == name:
            return c
    return None


def text(elem, name, default=None):
    c = child(elem, name) if elem is not None else None
    if c is None or c.text is None:
        return default
    return c.text.strip()


def artifact_path(repo, g, a, v, ext="jar"):
    return os.path.join(repo, *g.split("."), a, v, f"{a}-{v}.{ext}")


def artifact_url(base, g, a, v, ext="jar"):
    return f"{base}/{'/'.join(g.split('.'))}/{a}/{v}/{a}-{v}.{ext}"


class Fetcher:
    def __init__(self, base_url, repo):
        self.base_url = base_url
        self.repo = repo
        self.pom_cache = {}          # (g,a,v) -> path do pom local (baixado)
        self.downloaded = set()
        self.failed = []
        self.lock = threading.Lock()

    def curl(self, url, dest):
        """Baixa url para dest com curl (usa o proxy das variaveis de ambiente).
        Retorna True se HTTP 200 e o conteudo nao for uma pagina de erro."""
        tmp = dest + ".tmp"
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        r = subprocess.run(
            ["curl", "-fsSL", "--retry", "2", "--connect-timeout", "30",
             "-w", "%{http_code}", "-o", tmp, url],
            capture_output=True, text=True)
        code = (r.stdout or "").strip()
        if r.returncode != 0 or code != "200":
            try:
                os.remove(tmp)
            except OSError:
                pass
            return False
        # Rejeita pagina HTML de erro que porventura venha com 200.
        with open(tmp, "rb") as f:
            head = f.read(64)
        if head.lstrip().lower().startswith(b"<html"):
            os.remove(tmp)
            return False
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        os.replace(tmp, dest)
        return True

    def fetch(self, g, a, v, ext):
        dest = artifact_path(self.repo, g, a, v, ext)
        if os.path.exists(dest) and os.path.getsize(dest) > 0:
            return dest
        url = artifact_url(self.base_url, g, a, v, ext)
        ok = self.curl(url, dest)
        with self.lock:
            if ok:
                self.downloaded.add((g, a, v, ext))
            else:
                self.failed.append((g, a, v, ext, url))
        return dest if ok else None

    def fetch_pom(self, g, a, v):
        key = (g, a, v)
        if key in self.pom_cache:
            return self.pom_cache[key]
        dest = self.fetch(g, a, v, "pom")
        self.pom_cache[key] = dest
        return dest


class Pom:
    """POM efetivo (simplificado): propriedades + dependencyManagement +
    pluginManagement herdados da cadeia de parents, dependencias proprias."""

    def __init__(self, fetcher, g, a, v):
        self.g, self.a, self.v = g, a, v
        self.fetcher = fetcher
        self.packaging = "jar"
        self.properties = {}
        self.dep_mgmt = {}       # (g,a) -> dict(version, scope, type, optional)
        self.plugin_mgmt = {}    # (g,a) -> version
        self.dependencies = []   # lista de dicts
        self.plugins = []        # plugins declarados em <build>
        self._load(g, a, v, depth=0)

    def _load(self, g, a, v, depth):
        if depth > 12:
            raise RuntimeError(f"cadeia de parents profunda demais: {g}:{a}:{v}")
        pom_path = self.fetcher.fetch_pom(g, a, v)
        if pom_path is None:
            raise RuntimeError(f"nao foi possivel baixar o POM de {g}:{a}:{v}")
        try:
            with open(pom_path, "rb") as f:
                raw = f.read()
            # Alguns POMs usam entidades nao definidas (&foo;) que o
            # ElementTree rejeita: neutraliza as desconhecidas.
            text_raw = raw.decode("utf-8", errors="replace")
            text_raw = re.sub(r"&(?!(amp|lt|gt|quot|apos|#)[;])"
                              r"([A-Za-z][A-Za-z0-9._-]*);",
                              r"\2", text_raw)
            root = ET.fromstring(text_raw)
        except ET.ParseError as e:
            raise RuntimeError(f"POM invalido {pom_path} ({g}:{a}:{v}): {e}")

        # Relocation (ex.: artefato movido de grupo).
        reloc = child(child(root, "distributionManagement"), "relocation") \
            if child(root, "distributionManagement") is not None else None
        if reloc is not None and text(reloc, "groupId"):
            ng = text(reloc, "groupId") or g
            na = text(reloc, "artifactId") or a
            nv = text(reloc, "version") or v
            if (ng, na, nv) != (g, a, v):
                self._load(ng, na, nv, depth + 1)
                return

        parent = child(root, "parent")
        parent_pom = None
        if parent is not None:
            pg, pa, pv = (text(parent, "groupId"), text(parent, "artifactId"),
                          text(parent, "version"))
            parent_pom = Pom(self.fetcher, pg, pa, pv)
            # Herda tudo do parent; o filho sobrescreve depois.
            self.properties.update(parent_pom.properties)
            self.dep_mgmt.update(parent_pom.dep_mgmt)
            self.plugin_mgmt.update(parent_pom.plugin_mgmt)

        self.g = text(root, "groupId") or (parent_pom.g if parent_pom else g)
        self.a = text(root, "artifactId") or a
        self.v = text(root, "version") or (parent_pom.v if parent_pom else v)
        self.packaging = text(root, "packaging", "jar") or "jar"

        # Propriedades proprias (sobrescrevem as do parent).
        props = child(root, "properties")
        if props is not None:
            for p in props:
                if p.text:
                    self.properties[strip(p.tag)] = p.text.strip()
        # project.* sempre se refere ao artefato ATUAL, nao ao parent.
        # pom.* sao aliases aceitos pelo Maven para project.*.
        for prefix in ("project", "pom"):
            self.properties[f"{prefix}.groupId"] = self.g
            self.properties[f"{prefix}.artifactId"] = self.a
            self.properties[f"{prefix}.version"] = self.v
        if parent_pom is not None:
            for prefix in ("project.parent", "pom.parent"):
                self.properties[f"{prefix}.groupId"] = parent_pom.g
                self.properties[f"{prefix}.artifactId"] = parent_pom.a
                self.properties[f"{prefix}.version"] = parent_pom.v

        # dependencyManagement proprio (imports de BOM incluidos).
        dm = child(child(root, "dependencyManagement"), "dependencies") \
            if child(root, "dependencyManagement") is not None else None
        if dm is not None:
            for d in children(dm, "dependency"):
                dg, da = self.subst(text(d, "groupId")), self.subst(text(d, "artifactId"))
                scope = text(d, "scope", "compile")
                dtype = text(d, "type", "jar")
                ver = text(d, "version")
                if scope == "import" and dtype == "pom" and ver:
                    bom = Pom(self.fetcher, dg, da, self.subst(ver))
                    self.dep_mgmt.update(bom.dep_mgmt)
                elif dg and da:
                    self.dep_mgmt[(dg, da)] = {
                        "version": self.subst(ver) if ver else None,
                        "scope": scope, "type": dtype}

        # pluginManagement proprio.
        pm = child(child(child(root, "build"), "pluginManagement"), "plugins") \
            if child(root, "build") is not None else None
        if pm is not None:
            for p in children(pm, "plugin"):
                pg, pa = text(p, "groupId", "org.apache.maven.plugins"), \
                    text(p, "artifactId")
                ver = text(p, "version")
                if pa and ver:
                    self.plugin_mgmt[(pg, pa)] = self.subst(ver)

        # Dependencias proprias.
        deps = child(root, "dependencies")
        if deps is not None:
            for d in children(deps, "dependency"):
                dg, da = self.subst(text(d, "groupId")), self.subst(text(d, "artifactId"))
                if not dg or not da:
                    continue
                ver = text(d, "version")
                ver = self.subst(ver) if ver else None
                scope = text(d, "scope", "compile") or "compile"
                dtype = text(d, "type", "jar") or "jar"
                optional = (text(d, "optional", "false") == "true")
                exclusions = set()
                excl = child(d, "exclusions")
                if excl is not None:
                    for e in children(excl, "exclusion"):
                        exclusions.add((text(e, "groupId"), text(e, "artifactId")))
                self.dependencies.append({
                    "groupId": dg, "artifactId": da, "version": ver,
                    "scope": scope, "type": dtype, "optional": optional,
                    "exclusions": exclusions})

        # Plugins declarados em <build><plugins>.
        build = child(root, "build")
        if build is not None:
            plugins = child(build, "plugins")
            if plugins is not None:
                for p in children(plugins, "plugin"):
                    pg = text(p, "groupId", "org.apache.maven.plugins")
                    pa = text(p, "artifactId")
                    ver = text(p, "version")
                    if pa:
                        self.plugins.append({
                            "groupId": pg, "artifactId": pa,
                            "version": self.subst(ver) if ver else None})

    def subst(self, s):
        """Resolve ${prop} com as propriedades ja conhecidas (recursivo)."""
        if s is None:
            return None
        for _ in range(10):
            m = re.search(r"\$\{([^}]+)\}", s)
            if not m:
                break
            key = m.group(1)
            val = self.properties.get(key)
            if val is None:
                break
            s = s[:m.start()] + val + s[m.end():]
        return s

    def managed_version(self, g, a):
        e = self.dep_mgmt.get((g, a))
        return e["version"] if e else None


def resolve_version(pom, dep, root_pom, direct=False):
    """Versao de uma dependencia.

    Regra do Maven: o dependencyManagement do projeto sendo construido
    (root_pom) SOBRESCREVE a versao declarada nos POMs transitivos — e o
    mecanismo padrao para fixar versoes (ex.: o BOM do Spring Boot fixa
    jboss-logging 3.5.3.Final mesmo com o hibernate-core declarando
    3.5.0.Final). Excecao: dependencia DIRETA do projeto com versao
    explicita — ai a versao explicita vence o proprio dependencyManagement.
    Sem versao gerenciada, vale a versao explicita do POM que a declara, ou
    o dependencyManagement da cadeia desse POM."""
    if direct and dep["version"]:
        return dep["version"]
    v = root_pom.managed_version(dep["groupId"], dep["artifactId"])
    if v:
        return v
    if dep["version"]:
        return dep["version"]
    return pom.managed_version(dep["groupId"], dep["artifactId"])


def resolve_closure(fetcher, project_pom):
    """Resolve o fecho de dependencias do projeto (regras de escopo Maven,
    nearest-wins, first-wins, exclusoes, skip de optional)."""
    root_pom = project_pom  # POM do projeto: lido do disco, nao do Central
    resolved = {}   # (g,a) -> (version, depth)
    order = []      # (g,a,v,scope) na ordem de descoberta
    queue = deque()
    for dep in root_pom.dependencies:
        v = resolve_version(root_pom, dep, root_pom, direct=True)
        if not v:
            raise RuntimeError(f"sem versao para {dep['groupId']}:{dep['artifactId']}")
        queue.append((dep, v, dep["scope"], 1, set()))

    while queue:
        dep, version, scope, depth, inherited_excl = queue.popleft()
        key = (dep["groupId"], dep["artifactId"])
        if key in resolved and resolved[key][1] <= depth:
            continue
        if key in inherited_excl:
            continue
        resolved[key] = (version, depth)
        order.append((dep["groupId"], dep["artifactId"], version, scope))
        pom = Pom(fetcher, dep["groupId"], dep["artifactId"], version)
        for t in pom.dependencies:
            if t["optional"]:
                continue
            if (t["groupId"], t["artifactId"]) in dep["exclusions"]:
                continue
            if (t["groupId"], t["artifactId"]) in inherited_excl:
                continue
            new_scope = SCOPE_TABLE.get(scope, {}).get(t["scope"])
            if new_scope is None:
                continue
            if t["type"] not in ("jar", "test-jar"):
                continue
            tv = resolve_version(pom, t, root_pom)
            if not tv:
                raise RuntimeError(
                    f"sem versao para {t['groupId']}:{t['artifactId']} "
                    f"(via {dep['groupId']}:{dep['artifactId']})")
            queue.append((t, tv, new_scope, depth + 1,
                          inherited_excl | dep["exclusions"]))
    return root_pom, order


def resolve_plugin_deps(fetcher, g, a, v, root_pom, seen=None):
    """Dependencias compile/runtime de um plugin (recursivo)."""
    if seen is None:
        seen = set()
    out = []
    if (g, a, v) in seen:
        return out
    seen.add((g, a, v))
    pom = Pom(fetcher, g, a, v)
    for t in pom.dependencies:
        if t["optional"] or t["scope"] not in ("compile", "runtime"):
            continue
        # No realm do plugin, o "projeto raiz" e o proprio POM do plugin.
        tv = resolve_version(pom, t, pom)
        if not tv:
            continue
        out.append((t["groupId"], t["artifactId"], tv))
        out.extend(resolve_plugin_deps(fetcher, t["groupId"],
                                       t["artifactId"], tv, root_pom, seen))
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--project-pom", default=PROJECT_POM)
    ap.add_argument("--repo", default=LOCAL_REPO)
    ap.add_argument("--base-url", default=BASE_URL)
    args = ap.parse_args()

    fetcher = Fetcher(args.base_url, args.repo)

    # POM do projeto (lido do disco; o parent vem do Central via curl).
    root_el = ET.parse(args.project_pom).getroot()
    pg = text(child(root_el, "parent"), "groupId")
    pa = text(child(root_el, "parent"), "artifactId")
    pv = text(child(root_el, "parent"), "version")
    parent_pom = Pom(fetcher, pg, pa, pv)
    project = Pom.__new__(Pom)
    project.fetcher = fetcher
    project.properties = dict(parent_pom.properties)
    project.dep_mgmt = dict(parent_pom.dep_mgmt)
    project.plugin_mgmt = dict(parent_pom.plugin_mgmt)
    project.packaging = text(root_el, "packaging", "jar") or "jar"
    project.g = text(root_el, "groupId") or parent_pom.g
    project.a = text(root_el, "artifactId")
    project.v = text(root_el, "version") or parent_pom.v
    props = child(root_el, "properties")
    if props is not None:
        for p in props:
            if p.text:
                project.properties[strip(p.tag)] = p.text.strip()
    project.properties["project.groupId"] = project.g
    project.properties["project.artifactId"] = project.a
    project.properties["project.version"] = project.v
    dm = child(child(root_el, "dependencyManagement"), "dependencies") \
        if child(root_el, "dependencyManagement") is not None else None
    if dm is not None:
        for d in children(dm, "dependency"):
            dg, da = text(d, "groupId"), text(d, "artifactId")
            ver = text(d, "version")
            if dg and da:
                project.dep_mgmt[(dg, da)] = {
                    "version": project.subst(ver) if ver else None,
                    "scope": text(d, "scope", "compile"), "type": text(d, "type", "jar")}
    pm = child(child(child(root_el, "build"), "pluginManagement"), "plugins") \
        if child(root_el, "build") is not None else None
    if pm is not None:
        for p in children(pm, "plugin"):
            pg2 = text(p, "groupId", "org.apache.maven.plugins")
            pa2 = text(p, "artifactId")
            ver = text(p, "version")
            if pa2 and ver:
                project.plugin_mgmt[(pg2, pa2)] = project.subst(ver)
    project.dependencies = []
    deps = child(root_el, "dependencies")
    if deps is not None:
        for d in children(deps, "dependency"):
            dg, da = text(d, "groupId"), text(d, "artifactId")
            if not dg or not da:
                continue
            ver = text(d, "version")
            exclusions = set()
            excl = child(d, "exclusions")
            if excl is not None:
                for e in children(excl, "exclusion"):
                    exclusions.add((text(e, "groupId"), text(e, "artifactId")))
            project.dependencies.append({
                "groupId": dg, "artifactId": da,
                "version": project.subst(ver) if ver else None,
                "scope": text(d, "scope", "compile") or "compile",
                "type": text(d, "type", "jar") or "jar",
                "optional": text(d, "optional", "false") == "true",
                "exclusions": exclusions})
    project.plugins = []
    build = child(root_el, "build")
    if build is not None:
        plugins = child(build, "plugins")
        if plugins is not None:
            for p in children(plugins, "plugin"):
                pg2 = text(p, "groupId", "org.apache.maven.plugins")
                pa2 = text(p, "artifactId")
                ver = text(p, "version")
                if pa2:
                    project.plugins.append({
                        "groupId": pg2, "artifactId": pa2,
                        "version": project.subst(ver) if ver else None})

    # 1) Fecho de dependencias do projeto.
    print("== resolvendo fecho de dependencias ==", flush=True)
    root_pom, closure = resolve_closure(fetcher, project)
    print(f"dependencias no fecho: {len(closure)}", flush=True)

    # 2) Plugins + deps dos plugins (+ provider JUnit do Surefire).
    print("== resolvendo plugins ==", flush=True)
    plugin_artifacts = []   # (g,a,v)
    for (pg2, pa2) in NEEDED_PLUGINS:
        ver = project.plugin_mgmt.get((pg2, pa2)) \
            or MAVEN_DEFAULT_PLUGIN_VERSIONS.get((pg2, pa2))
        if not ver:
            print(f"AVISO: sem versao para plugin {pg2}:{pa2}, pulando")
            continue
        print(f"plugin {pg2}:{pa2}:{ver}", flush=True)
        plugin_artifacts.append((pg2, pa2, ver))
        plugin_artifacts.extend(
            resolve_plugin_deps(fetcher, pg2, pa2, ver, project))
        if pa2 == "maven-surefire-plugin":
            # Provider JUnit Platform: o Surefire resolve dinamicamente.
            plugin_artifacts.append(
                ("org.apache.maven.surefire", "surefire-junit-platform", ver))
            plugin_artifacts.extend(resolve_plugin_deps(
                fetcher, "org.apache.maven.surefire",
                "surefire-junit-platform", ver, project))
            plugin_artifacts.append(
                ("org.apache.maven.surefire", "surefire-junit47", ver))

    # 3) Baixar tudo em paralelo.
    to_download = set()
    for (g, a, v, scope) in closure:
        to_download.add((g, a, v, "pom"))
        pom = Pom(fetcher, g, a, v)
        # Quase todo packaging gera um .jar (jar, bundle, maven-plugin...);
        # so "pom" nao tem artefato principal.
        if pom.packaging != "pom":
            to_download.add((g, a, v, "jar"))
    for (g, a, v) in plugin_artifacts:
        to_download.add((g, a, v, "pom"))
        to_download.add((g, a, v, "jar"))
    # O POM do parent tambem precisa estar no repo local.
    to_download.add((pg, pa, pv, "pom"))
    bom = Pom(fetcher, pg, pa, pv)
    print(f"artefatos a baixar/verificar: {len(to_download)}", flush=True)

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
        list(ex.map(lambda t: fetcher.fetch(*t), sorted(to_download)))

    print(f"\nbaixados nesta execucao: {len(fetcher.downloaded)}")
    if fetcher.failed:
        print(f"FALHAS ({len(fetcher.failed)}):")
        for f in fetcher.failed:
            print("  ", f)
        sys.exit(1)
    # Maven 3.9 em modo offline so aceita artefatos com _remote.repositories
    # apontando para o repo de origem ("central"); sem ele, o artefato e
    # considerado "nunca baixado" mesmo existindo no disco.
    write_remote_repositories(args.repo)
    print("OK: todos os artefatos presentes em", args.repo)


def write_remote_repositories(repo):
    for dirpath, _dirnames, filenames in os.walk(repo):
        arts = [f for f in sorted(filenames)
                if f.endswith((".pom", ".jar")) and not f.endswith(".tmp")]
        if not arts:
            continue
        lines = ["#NOTE: This is a Maven Resolver internal implementation file, "
                 "its format can be changed without prior notice.",
                 "# Generated by fetch-deps.py (curl offline bootstrap)"]
        lines += [f"{f}>central=" for f in arts]
        with open(os.path.join(dirpath, "_remote.repositories"), "w") as fh:
            fh.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
