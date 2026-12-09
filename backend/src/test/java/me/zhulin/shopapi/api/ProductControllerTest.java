package me.zhulin.shopapi.api;

import me.zhulin.shopapi.entity.ProductInfo;
import me.zhulin.shopapi.service.ProductService;
import me.zhulin.shopapi.vo.request.ProductRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    private ProductController productController;

    @BeforeEach
    void setUp() {
        productController = new ProductController(productService);
    }

    private ProductInfo producto(String id) {
        ProductInfo p = new ProductInfo();
        p.setProductId(id);
        return p;
    }

    private ProductRequest solicitudProducto(String id) {
        ProductRequest request = new ProductRequest();
        request.setProductId(id);
        return request;
    }

    @Test
    void showOneDevuelveElProducto() {
        ProductInfo producto = producto("B0001");

        when(productService.findOne("B0001"))
                .thenReturn(producto);

        assertSame(producto, productController.showOne("B0001"));
    }

    @Test
    void createConCodigoRepetidoDevuelve400YNoGuarda() {
        ProductRequest nuevo = solicitudProducto("B0001");

        BindingResult errores =
                new BeanPropertyBindingResult(nuevo, "product");

        when(productService.findOne("B0001"))
                .thenReturn(producto("B0001"));

        ResponseEntity<?> respuesta =
                productController.create(nuevo, errores);

        assertEquals(HttpStatus.BAD_REQUEST,
                respuesta.getStatusCode());

        verify(productService, never()).save(any());
    }

    @Test
    void createProductoNuevoDevuelve200YGuarda() {
        ProductRequest nuevo = solicitudProducto("X0001");

        BindingResult errores =
                new BeanPropertyBindingResult(nuevo, "product");

        when(productService.findOne("X0001")).thenReturn(null);

        when(productService.save(any(ProductInfo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> respuesta =
                productController.create(nuevo, errores);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());

        verify(productService).save(
                argThat(p -> "X0001".equals(p.getProductId()))
        );
    }

    @Test
    void editConIdDistintoDevuelve400() {
        ProductRequest cuerpo = solicitudProducto("B0002");

        BindingResult errores =
                new BeanPropertyBindingResult(cuerpo, "product");

        ResponseEntity<?> respuesta =
                productController.edit("B0001", cuerpo, errores);

        assertEquals(HttpStatus.BAD_REQUEST,
                respuesta.getStatusCode());

        verify(productService, never()).update(any());
    }

    @Test
    void createConvierteCorrectamenteDtoAEntidad() {
        ProductRequest request = solicitudProducto("X0002");

        request.setProductName("Producto de prueba");
        request.setProductPrice(new BigDecimal("25.50"));
        request.setProductStock(10);
        request.setProductDescription("Descripcion");
        request.setProductIcon("imagen.png");
        request.setProductStatus(0);
        request.setCategoryType(1);

        BindingResult errores =
                new BeanPropertyBindingResult(request, "product");

        when(productService.findOne("X0002")).thenReturn(null);

        when(productService.save(any(ProductInfo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> respuesta =
                productController.create(request, errores);

        ArgumentCaptor<ProductInfo> captor =
                ArgumentCaptor.forClass(ProductInfo.class);

        verify(productService).save(captor.capture());

        ProductInfo guardado = captor.getValue();

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(request.getProductId(), guardado.getProductId());
        assertEquals(request.getProductName(), guardado.getProductName());
        assertEquals(request.getProductPrice(), guardado.getProductPrice());
        assertEquals(request.getProductStock(), guardado.getProductStock());
        assertEquals(request.getProductDescription(), guardado.getProductDescription());
        assertEquals(request.getProductIcon(), guardado.getProductIcon());
        assertEquals(request.getProductStatus(), guardado.getProductStatus());
        assertEquals(request.getCategoryType(), guardado.getCategoryType());

        assertNull(guardado.getCreateTime());
        assertNull(guardado.getUpdateTime());
    }

    @Test
    void editConIdCorrectoDevuelve200YActualiza() {
        ProductRequest request = solicitudProducto("B0001");
        request.setProductName("Producto actualizado");

        BindingResult errores =
                new BeanPropertyBindingResult(request, "product");

        when(productService.update(any(ProductInfo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> respuesta =
                productController.edit("B0001", request, errores);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());

        verify(productService).update(
                argThat(p -> "B0001".equals(p.getProductId())
                        && "Producto actualizado".equals(p.getProductName()))
        );
    }
}