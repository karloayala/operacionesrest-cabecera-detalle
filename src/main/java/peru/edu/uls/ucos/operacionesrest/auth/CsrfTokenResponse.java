package peru.edu.uls.ucos.operacionesrest.auth;

public record CsrfTokenResponse(String token, String headerName) {}
