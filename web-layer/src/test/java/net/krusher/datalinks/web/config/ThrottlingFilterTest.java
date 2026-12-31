package net.krusher.datalinks.web.config;

import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThrottlingFilterTest {

    private static ThrottlingFilter filter() {
        ThrottlingFilter filter = new ThrottlingFilter();
        filter.capacity = 3;
        filter.refillTokens = 1;
        filter.refillMinutes = 1;
        filter.authCapacity = 1;

        RoutingContext rc = Mockito.mock(RoutingContext.class);
        HttpServerRequest req = Mockito.mock(HttpServerRequest.class);
        SocketAddress sa = Mockito.mock(SocketAddress.class);
        Mockito.when(rc.request()).thenReturn(req);
        Mockito.when(req.remoteAddress()).thenReturn(sa);
        Mockito.when(sa.host()).thenReturn("1.2.3.4");
        filter.routingContext = rc;
        return filter;
    }

    private static ContainerRequestContext request(String path) {
        ContainerRequestContext context = Mockito.mock(ContainerRequestContext.class);
        UriInfo uriInfo = Mockito.mock(UriInfo.class);
        Mockito.when(uriInfo.getPath()).thenReturn(path);
        Mockito.when(context.getUriInfo()).thenReturn(uriInfo);
        return context;
    }

    private static void assertRejected(ContainerRequestContext context) {
        ArgumentCaptor<Response> response = ArgumentCaptor.forClass(Response.class);
        Mockito.verify(context).abortWith(response.capture());
        assertEquals(429, response.getValue().getStatus());
    }

    @Test
    void rejectsWhenTheAllowanceIsUsedUp() throws Exception {
        ThrottlingFilter filter = filter();
        for (int i = 0; i < 3; i++) {
            ContainerRequestContext allowed = request("/page/Index");
            filter.filter(allowed);
            Mockito.verify(allowed, Mockito.never()).abortWith(Mockito.any());
        }
        ContainerRequestContext rejected = request("/page/Index");
        filter.filter(rejected);
        assertRejected(rejected);
    }

    @Test
    void credentialEndpointsHaveAStricterLimit() throws Exception {
        ThrottlingFilter filter = filter();
        filter.filter(request("/user/login"));
        ContainerRequestContext second = request("/user/login");
        filter.filter(second);
        assertRejected(second);
    }
}
