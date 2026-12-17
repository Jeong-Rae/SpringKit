public interface PlayerAuthenticationRepository {
    Optional<PlayerAuthenticationResult> findById(PlayerId id);

    Optional<PlayerAuthenticationResult> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<PlayerAuthenticationResult> findByOAuth(OAuthCredential identity);

    void register(PlayerAuthentication authentication, String username);

    void savePassword(PlayerAuthentication authentication);

    void saveRefreshTokenHash(PlayerId id, byte[] hash);

    boolean matchesRefreshTokenHash(PlayerId id, byte[] hash);

    void deleteAccount(PlayerId id);
}
