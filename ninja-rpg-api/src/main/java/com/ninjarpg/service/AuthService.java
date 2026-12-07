package com.ninjarpg.service;

import com.ninjarpg.config.JwtService;
import com.ninjarpg.domain.model.*;
import com.ninjarpg.dto.AuthResponse;
import com.ninjarpg.dto.RegisterRequest;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Autenticação: cadastro dá 500 ouro + 50 gemas grátis e 4 personagens iniciais (time completo). */
@Service
public class AuthService {
    // Personagens iniciais do catálogo (seed V2): 1 Ren Kagura (principal), 3 Mira Sazanami, 5 Sora Inazuma, 7 Dain Kurogane
    private static final long[] STARTERS = {1L, 3L, 5L, 7L};

    private final UserRepository users;
    private final GameCharacterRepository characters;
    private final JutsuRepository jutsus;
    private final PlayerCharacterRepository playerCharacters;
    private final PlayerJutsuRepository playerJutsus;
    private final ArenaProfileRepository arenaProfiles;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, GameCharacterRepository characters, JutsuRepository jutsus,
                       PlayerCharacterRepository playerCharacters, PlayerJutsuRepository playerJutsus,
                       ArenaProfileRepository arenaProfiles, PasswordEncoder passwordEncoder, JwtService jwt) {
        this.users = users; this.characters = characters; this.jutsus = jutsus;
        this.playerCharacters = playerCharacters; this.playerJutsus = playerJutsus;
        this.arenaProfiles = arenaProfiles; this.passwordEncoder = passwordEncoder; this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmail(req.email())) throw new ApiException("EMAIL_EM_USO", "E-mail já cadastrado", HttpStatus.CONFLICT);
        if (users.existsByUsername(req.username())) throw new ApiException("USUARIO_EM_USO", "Nome de usuário já em uso", HttpStatus.CONFLICT);
        User user = users.save(User.builder().username(req.username()).email(req.email())
                .passwordHash(passwordEncoder.encode(req.password())).gold(500).freeGems(50).premiumGems(0).accountLevel(1).build());
        java.util.List<Long> starterIds = new java.util.ArrayList<>();
        for (int i = 0; i < STARTERS.length; i++) {
            GameCharacter gc = characters.findById(STARTERS[i])
                    .orElseThrow(() -> new ApiException("CATALOGO_INCOMPLETO", "Catálogo de personagens incompleto"));
            PlayerCharacter pc = playerCharacters.save(PlayerCharacter.builder().user(user).character(gc)
                    .level(1).xp(0).starRank(1).teamSlot(i + 1).main(i == 0).build());
            starterIds.add(pc.getId());
            for (Jutsu j : jutsus.findByCharacterIdOrderByIdAsc(gc.getId())) {
                playerJutsus.save(PlayerJutsu.builder().playerCharacter(pc).jutsu(j).level(1).build());
            }
        }
        arenaProfiles.save(ArenaProfile.builder().userId(user.getId()).rating(1000).wins(0).losses(0)
                .defenseTeam(starterIds.toString()).build());
        return new AuthResponse(jwt.generateAccess(user.getId(), user.getUsername()),
                jwt.generateRefresh(user.getId()), user.getId(), user.getUsername(),
                user.getGold(), user.getFreeGems(), user.getPremiumGems());
    }

    public AuthResponse login(String email, String password) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ApiException("CREDENCIAIS_INVALIDAS", "E-mail ou senha inválidos", HttpStatus.UNAUTHORIZED));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException("CREDENCIAIS_INVALIDAS", "E-mail ou senha inválidos", HttpStatus.UNAUTHORIZED);
        }
        return new AuthResponse(jwt.generateAccess(user.getId(), user.getUsername()),
                jwt.generateRefresh(user.getId()), user.getId(), user.getUsername(),
                user.getGold(), user.getFreeGems(), user.getPremiumGems());
    }

    public AuthResponse me(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new ApiException("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado", HttpStatus.UNAUTHORIZED));
        return new AuthResponse(null, null, user.getId(), user.getUsername(),
                user.getGold(), user.getFreeGems(), user.getPremiumGems());
    }

    public AuthResponse refresh(String refreshToken) {        var claims = jwt.parse(refreshToken);
        if (!"refresh".equals(claims.get("type"))) throw new ApiException("TOKEN_INVALIDO", "Refresh token inválido", HttpStatus.UNAUTHORIZED);
        Long userId = Long.parseLong(claims.getSubject());
        User user = users.findById(userId).orElseThrow(() -> new ApiException("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado", HttpStatus.UNAUTHORIZED));
        // Rotativo: emite um novo par (acesso + refresh)
        return new AuthResponse(jwt.generateAccess(user.getId(), user.getUsername()),
                jwt.generateRefresh(user.getId()), user.getId(), user.getUsername(),
                user.getGold(), user.getFreeGems(), user.getPremiumGems());
    }
}
