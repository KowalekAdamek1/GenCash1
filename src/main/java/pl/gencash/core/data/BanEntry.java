package pl.gencash.core.data;

public record BanEntry(
        String targetName,
        String reason,
        String adminName,
        long expiresAt // -1 = perm
) {
    public boolean isExpired() {
        return expiresAt != -1 && System.currentTimeMillis() > expiresAt;
    }
}
