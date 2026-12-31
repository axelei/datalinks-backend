package net.krusher.datalinks.web.config;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import net.krusher.datalinks.domain.exception.EngineException;

@Provider
public class EngineExceptionMapper implements ExceptionMapper<EngineException> {

    @Override
    public Response toResponse(EngineException exception) {
        Response.Status status = switch (exception.getErrorType()) {
            case PERMISSIONS_ERROR -> Response.Status.FORBIDDEN;
            case PAGE_NOT_FOUND, FILE_NOT_FOUND, USER_NOT_FOUND -> Response.Status.NOT_FOUND;
            case BAD_REQUEST, UPLOAD_ERROR -> Response.Status.BAD_REQUEST;
            default -> Response.Status.INTERNAL_SERVER_ERROR;
        };
        return Response.status(status).build();
    }
}
