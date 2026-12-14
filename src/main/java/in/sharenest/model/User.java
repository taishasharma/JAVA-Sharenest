package in.sharenest.model;

public record User(
        int id,
        String fullName,
        String email,
        String phoneNumber,
        String role
) {
    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }
}