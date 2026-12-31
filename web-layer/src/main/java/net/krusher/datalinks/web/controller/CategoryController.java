package net.krusher.datalinks.web.controller;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.krusher.datalinks.application.handler.category.CreateCategoryCommandHandler;
import net.krusher.datalinks.application.handler.category.DeleteCategoryCommandHandler;
import net.krusher.datalinks.application.handler.category.FindCategoriesCommandHandler;
import net.krusher.datalinks.application.handler.category.FindCategoryPagesCommandHandler;
import net.krusher.datalinks.application.handler.category.GetCategoriesCommandHandler;
import net.krusher.datalinks.application.handler.category.GetCategoryCommandHandler;
import net.krusher.datalinks.domain.model.page.Category;
import net.krusher.datalinks.domain.model.page.PageShort;
import net.krusher.datalinks.web.mapper.PaginationCommandMapper;
import net.krusher.datalinks.web.mapper.SearchPaginationCommandMapper;
import net.krusher.datalinks.web.model.PaginationModel;
import net.krusher.datalinks.web.model.SearchPaginationModel;

import java.util.List;

import static net.krusher.datalinks.web.common.ControllerUtil.AUTH_HEADER;
import static net.krusher.datalinks.web.common.ControllerUtil.toLoginToken;

import lombok.AllArgsConstructor;
@Path("/category")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@AllArgsConstructor(onConstructor_ = @Inject)
public class CategoryController {

    private final GetCategoriesCommandHandler getCategoriesCommandHandler;
    private final DeleteCategoryCommandHandler deleteCategoryCommandHandler;
    private final CreateCategoryCommandHandler createCategoryCommandHandler;
    private final GetCategoryCommandHandler getCategoryCommandHandler;
    private final FindCategoriesCommandHandler findCategoriesCommandHandler;
    private final FindCategoryPagesCommandHandler findCategoryPagesCommandHandler;
    private final PaginationCommandMapper paginationCommandMapper;
    private final SearchPaginationCommandMapper searchPaginationCommandMapper;


    @GET
    @Path("all")
    public Response getAll(@QueryParam("page") @DefaultValue("0") int page,
                           @QueryParam("pageSize") @DefaultValue("10") int pageSize) {
        PaginationModel paginationModel = new PaginationModel();
        paginationModel.setPage(page);
        paginationModel.setPageSize(pageSize);
        List<Category> categories = getCategoriesCommandHandler.handler(paginationCommandMapper.toCommand(paginationModel));
        return Response.ok(categories).build();
    }

    @DELETE
    @Path("delete/{name}")
    public Response delete(@PathParam("name") String name,
                           @HeaderParam(AUTH_HEADER) String userToken) {
        deleteCategoryCommandHandler.handler(name, toLoginToken(userToken));
        return Response.ok("OK").build();
    }

    @PUT
    @Path("add")
    @Consumes(MediaType.WILDCARD)
    public Response update(String name,
                           @HeaderParam(AUTH_HEADER) String userToken) {
        createCategoryCommandHandler.handler(name, toLoginToken(userToken));
        return Response.ok("OK").build();
    }

    @GET
    @Path("get/{name}")
    public Response get(@PathParam("name") String name) {
        return getCategoryCommandHandler.handler(name)
                .map(c -> Response.ok(c).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @GET
    @Path("find/{query}")
    public Response find(@PathParam("query") String query) {
        return Response.ok(findCategoriesCommandHandler.handler(query)).build();
    }

    @GET
    @Path("findPages/{query}")
    public Response findPages(@PathParam("query") String query,
                              @QueryParam("page") @DefaultValue("0") int page,
                              @QueryParam("pageSize") @DefaultValue("10") int pageSize,
                              @HeaderParam(AUTH_HEADER) String userToken) {
        SearchPaginationModel spm = SearchPaginationModel.builder().query(query).page(page).pageSize(pageSize).build();
        List<PageShort> pages = findCategoryPagesCommandHandler.handler(
                searchPaginationCommandMapper.toCommand(spm), toLoginToken(userToken));
        return Response.ok(pages).build();
    }
}
