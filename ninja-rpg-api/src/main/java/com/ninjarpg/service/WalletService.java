package com.ninjarpg.service;

import com.ninjarpg.domain.model.User;
import com.ninjarpg.domain.model.WalletTransaction;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.UserRepository;
import com.ninjarpg.repository.WalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carteira: toda alteração passa por aqui e grava uma linha em wallet_transactions.
 * Gasto consome primeiro as gemas gratuitas, depois as premium. Saldo nunca fica negativo
 * (bloqueio otimista @Version em User + checagem dentro da transação).
 */
@Service
public class WalletService {
    private final UserRepository users;
    private final WalletTransactionRepository transactions;

    public WalletService(UserRepository users, WalletTransactionRepository transactions) {
        this.users = users; this.transactions = transactions;
    }

    @Transactional
    public void gainGold(Long userId, long amount, String reason, String idempotencyKey) {
        if (amount <= 0) return;
        if (idempotencyKey != null && transactions.existsByIdempotencyKey(idempotencyKey)) return;
        User u = users.findById(userId).orElseThrow(() -> new ApiException("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado"));
        u.setGold(u.getGold() + amount);
        users.save(u);
        transactions.save(WalletTransaction.builder().userId(userId).currency("GOLD").delta(amount)
                .reason(reason).balanceAfter(u.getGold()).idempotencyKey(idempotencyKey).build());
    }

    @Transactional
    public void spendGold(Long userId, long amount, String reason, String idempotencyKey) {
        if (idempotencyKey != null && transactions.existsByIdempotencyKey(idempotencyKey)) return;
        User u = users.findById(userId).orElseThrow(() -> new ApiException("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado"));
        if (u.getGold() < amount) throw new ApiException("OURO_INSUFICIENTE", "Ouro insuficiente");
        u.setGold(u.getGold() - amount);
        users.save(u);
        transactions.save(WalletTransaction.builder().userId(userId).currency("GOLD").delta(-amount)
                .reason(reason).balanceAfter(u.getGold()).idempotencyKey(idempotencyKey).build());
    }

    /** Gasta gemas: gratuitas primeiro, depois premium. Retorna quanto saiu de cada tipo. */
    @Transactional
    public long[] spendGems(Long userId, long amount, String reason, String idempotencyKey) {
        if (idempotencyKey != null && transactions.existsByIdempotencyKey(idempotencyKey)) return new long[]{0, 0};
        User u = users.findById(userId).orElseThrow(() -> new ApiException("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado"));
        if (u.getFreeGems() + u.getPremiumGems() < amount) throw new ApiException("GEMAS_INSUFICIENTES", "Gemas insuficientes");
        long fromFree = Math.min(u.getFreeGems(), amount);
        long fromPremium = amount - fromFree;
        u.setFreeGems(u.getFreeGems() - fromFree);
        u.setPremiumGems(u.getPremiumGems() - fromPremium);
        users.save(u);
        if (fromFree > 0) transactions.save(WalletTransaction.builder().userId(userId).currency("FREE_GEMS").delta(-fromFree).reason(reason).balanceAfter(u.getFreeGems()).idempotencyKey(idempotencyKey).build());
        if (fromPremium > 0) transactions.save(WalletTransaction.builder().userId(userId).currency("PREMIUM_GEMS").delta(-fromPremium).reason(reason).balanceAfter(u.getPremiumGems()).idempotencyKey(idempotencyKey + ":premium").build());
        return new long[]{fromFree, fromPremium};
    }

    @Transactional
    public void gainGems(Long userId, long free, long premium, String reason, String idempotencyKey) {
        if (idempotencyKey != null && transactions.existsByIdempotencyKey(idempotencyKey)) return;
        User u = users.findById(userId).orElseThrow(() -> new ApiException("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado"));
        u.setFreeGems(u.getFreeGems() + free);
        u.setPremiumGems(u.getPremiumGems() + premium);
        users.save(u);
        if (free > 0) transactions.save(WalletTransaction.builder().userId(userId).currency("FREE_GEMS").delta(free).reason(reason).balanceAfter(u.getFreeGems()).idempotencyKey(idempotencyKey).build());
        if (premium > 0) transactions.save(WalletTransaction.builder().userId(userId).currency("PREMIUM_GEMS").delta(premium).reason(reason).balanceAfter(u.getPremiumGems()).idempotencyKey(idempotencyKey + ":premium").build());
    }
}
