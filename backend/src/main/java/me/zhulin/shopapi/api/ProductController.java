package me.zhulin.shopapi.api;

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
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/product")
    public Page<ProductInfo> findAll(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "3") Integer size) {

        return productService.findAll(PageRequest.of(page - 1, size));
    }

    @GetMapping("/product/{productId}")
    public ProductInfo showOne(@PathVariable("productId") String productId) {
        return productService.findOne(productId);
    }

    @PostMapping("/seller/product/new")
    public ResponseEntity<Object> create(
            @Valid @RequestBody ProductRequest request,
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

    @PutMapping("/seller/product/{id}/edit")
    public ResponseEntity<Object> edit(
            @PathVariable("id") String productId,
            @Valid @RequestBody ProductRequest request,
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

    @DeleteMapping("/seller/product/{id}/delete")
    public ResponseEntity<Void> delete(
            @PathVariable("id") String productId) {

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