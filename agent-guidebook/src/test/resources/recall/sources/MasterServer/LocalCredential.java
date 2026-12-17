LocalCredential(String email, HashedPassword hashedPassword) {
    if (email == null || email.isBlank()) {
        throw new IllegalArgumentException("로컬 로그인 이메일이 필요합니다.");
    }
    this.email = email;
    replacePasswordHash(hashedPassword);
}

public HashedPassword hashedPassword() {
    return hashedPassword;
}

boolean hasEmail(String email) {
    return this.email.equals(email);
}
