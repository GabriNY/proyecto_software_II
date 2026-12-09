package me.zhulin.shopapi.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;
import me.zhulin.shopapi.entity.ProductInfo;
import me.zhulin.shopapi.service.ProductService;
import me.zhulin.shopapi.vo.request.ProductRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@CrossOrigin
@RestController
@Tag(name = "Productos", description = "Consulta del catálogo y administración de productos.")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "Listar productos",
            description = "Devuelve una página de productos. La numeración de páginas comienza en 1.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de productos", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Parámetro de consulta con formato no válido", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @GetMapping("/product")
    public Page<ProductInfo> findAll(
            @Parameter(description = "Número de página, comenzando en 1.") @RequestParam(value = "page", defaultValue = "1") Integer page,
            @Parameter(description = "Cantidad de elementos por página; valor por defecto: 3.") @RequestParam(value = "size", defaultValue = "3") Integer size) {

        return productService.findAll(PageRequest.of(page - 1, size));
    }

    @Operation(summary = "Consultar producto",
            description = "Busca un producto por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resultado de la consulta del producto", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductInfo.class)))
    })
    @GetMapping("/product/{productId}")
    public ProductInfo showOne(@Parameter(description = "Identificador del producto.") @PathVariable("productId") String productId) {
        return productService.findOne(productId);
    }

    @Operation(summary = "Crear producto",
            description = "Requiere rol MANAGER. Valida el producto y comprueba que su identificador no esté registrado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto guardado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductInfo.class))),
            @ApiResponse(responseCode = "400", description = "Validación incorrecta o identificador duplicado", content = @Content(mediaType = "application/json", schema = @Schema(type = "object", description = "Resultado de validación BindingResult"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PostMapping("/seller/product/new")
    public ResponseEntity<Object> create(
    @Valid
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Datos del producto según el modelo ProductRequest.",
        required = true
    )
    @RequestBody ProductRequest request,

    @Parameter(hidden = true)
    BindingResult bindingResult) {  
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(bindingResult);
        }

        if (productService.findOne(request.getProductId()) != null) {
            bindingResult.rejectValue("productId", "error.product",
                    "There is already a product with the code provided");
        }

        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(bindingResult);
        }

        ProductInfo product = toEntity(request);

        return ResponseEntity.ok(productService.save(product));
    }

    @Operation(summary = "Editar producto",
            description = "Requiere rol EMPLOYEE o MANAGER. El identificador de la URL debe coincidir con el del cuerpo.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductInfo.class))),
            @ApiResponse(responseCode = "400", description = "Validación incorrecta o identificadores diferentes", content = {
                    @Content(mediaType = "application/json", schema = @Schema(description = "Resultado de validación BindingResult o mensaje de error")),
                    @Content(mediaType = "text/plain", schema = @Schema(type = "string", example = "Id Not Matched"))
            }),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PutMapping("/seller/product/{id}/edit")
    public ResponseEntity<Object> edit(
    @Parameter(description = "Identificador del producto.")
    @PathVariable("id") String productId,

    @Valid
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Datos del producto según el modelo ProductRequest.",
        required = true
    )
    @RequestBody ProductRequest request,

    @Parameter(hidden = true)
    BindingResult bindingResult) {

        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(bindingResult);
        }

        if (!productId.equals(request.getProductId())) {
            return ResponseEntity.badRequest().body("Id Not Matched");
        }

        ProductInfo product = toEntity(request);

        return ResponseEntity.ok(productService.update(product));
    }

    @Operation(summary = "Eliminar producto",
            description = "Requiere rol MANAGER. Solicita la eliminación del producto indicado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada sin cuerpo de respuesta", content = @Content),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @DeleteMapping("/seller/product/{id}/delete")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identificador del producto.") @PathVariable("id") String productId) {

        productService.delete(productId);

        return ResponseEntity.ok().build();
    }

    private ProductInfo toEntity(ProductRequest request) {
        ProductInfo product = new ProductInfo();

        product.setProductId(request.getProductId());
        product.setProductName(request.getProductName());
        product.setProductPrice(request.getProductPrice());
        product.setProductStock(request.getProductStock());
        product.setProductDescription(request.getProductDescription());
        product.setProductIcon(request.getProductIcon());
        product.setProductStatus(request.getProductStatus());
        product.setCategoryType(request.getCategoryType());

        return product;
    }
}