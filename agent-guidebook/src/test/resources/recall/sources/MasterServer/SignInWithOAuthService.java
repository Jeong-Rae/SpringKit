@Transactional
public OAuthSignInResult signIn(OAuthCredential credential, OAuthIdentityResult identity) {
    Optional<PlayerAuthenticationResult> existingAccount = authenticationRepository.findByOAuth(credential);
    boolean hasExistingAccount = existingAccount.isPresent();
    if (hasExistingAccount) {
        return signInExistingPlayer(existingAccount.get());
    }

    return registerAndSignIn(credential, identity);
}

private OAuthSignInResult signInExistingPlayer(PlayerAuthenticationResult account) {
    Player player = playerRepository
            .findById(account.authentication().playerId())
            .orElseThrow(() -> new BusinessException(ErrorCode.PLAYER_NOT_FOUND, HttpStatus.NOT_FOUND));

    return new OAuthSignInResult(
            player.id(), player.name(), account.username(), player.experience(), account.roles());
}
