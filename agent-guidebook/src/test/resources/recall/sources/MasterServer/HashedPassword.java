public record HashedPassword(String value) {
    public HashedPassword {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("비밀번호 해시가 필요합니다.");
        }
    }

    @Override
    public String toString() {
        return "HashedPassword";
    }
}
