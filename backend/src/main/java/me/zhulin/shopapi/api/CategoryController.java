package me.zhulin.shopapi.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import me.zhulin.shopapi.entity.ProductCategory;
import me.zhulin.shopapi.entity.ProductInfo;
import me.zhulin.shopapi.service.CategoryService;
import me.zhulin.shopapi.service.ProductService;
import me.zhulin.shopapi.vo.response.CategoryPage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import me.zhulin.shopapi.exception.MyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@CrossOrigin
@Tag(name = "Categorías", description = "Consulta de categorías y sus productos paginados.")
public class CategoryController {

    private final CategoryService categoryService;
    private final ProductService productService;

    public CategoryController(CategoryService categoryService,
                              ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @Operation(summary = "Consultar categoría",
            description = "Devuelve el nombre de la categoría y una página de sus productos. La numeración comienza en 1.")
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Categoría y página de productos",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = CategoryPage.class))),
        @ApiResponse(responseCode = "400",
                description = "Parámetro de ruta o consulta con formato no válido",
                content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
        @ApiResponse(responseCode = "404",
                description = "La categoría solicitada no existe",
                content = @Content(schema = @Schema(description = "Respuesta de categoría no encontrada")))
    })
    @GetMapping("/category/{type}")
    public CategoryPage showOne(
            @Parameter(description = "Tipo numérico de la categoría.") @PathVariable("type") Integer categoryType,
            @Parameter(description = "Número de página, comenzando en 1.") @RequestParam(value = "page", defaultValue = "1") Integer page,
            @Parameter(description = "Cantidad de elementos por página; valor por defecto: 3.") @RequestParam(value = "size", defaultValue = "3") Integer size) {

        ProductCategory categoria;
                try {
                categoria = categoryService.findByCategoryType(categoryType);
                } catch (MyException e) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Category not found");
                }

        Page<ProductInfo> productos = productService.findAllInCategory(
                categoryType, PageRequest.of(page - 1, size));

        return new CategoryPage(categoria.getCategoryName(), productos);
    }
}