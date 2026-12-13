package u.ecom_user_be.dto.response;

/** Display name for one email; deliberately carries nothing else about the user. */
public record UserNameResponse(String email, String name) {
}
