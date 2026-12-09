package me.zhulin.shopapi.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import me.zhulin.shopapi.vo.request.UserRequest;
import me.zhulin.shopapi.entity.User;
import me.zhulin.shopapi.security.JWT.JwtProvider;
import me.zhulin.shopapi.service.UserService;
import me.zhulin.shopapi.vo.request.LoginForm;
import me.zhulin.shopapi.vo.response.JwtResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/**
 * Created By Zhu Lin on 1/1/2019.
 */
@CrossOrigin
@RestController
@Tag(name = "Usuarios y autenticación", description = "Registro, inicio de sesión y gestión del perfil.")
public class UserController {

    @Autowired
    UserService userService;


    @Autowired
    JwtProvider jwtProvider;

    @Autowired
    AuthenticationManager authenticationManager;

    @Operation(summary = "Iniciar sesión",
            description = "Autentica las credenciales y devuelve un JWT junto con el email, nombre y rol del usuario.")
    @ApiResponse(responseCode = "200", description = "Autenticación correcta", content = @Content(mediaType = "application/json", schema = @Schema(implementation = JwtResponse.class)))
     @ApiResponse(responseCode = "401", description = "Credenciales rechazadas", content = @Content)
    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Credenciales: nombre de usuario y contraseña.", required = true) @RequestBody LoginForm loginForm) {
        // throws Exception if authentication failed

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginForm.getUsername(), loginForm.getPassword()));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtProvider.generate(authentication);
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User user = userService.findOne(userDetails.getUsername());
            return ResponseEntity.ok(new JwtResponse(jwt, user.getEmail(), user.getName(), user.getRole()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }
    @Operation(
        summary = "Registrar usuario",
        description = "Registra un usuario mediante el servicio de usuarios."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Usuario registrado",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = User.class)
        )
    )
    @ApiResponse(
        responseCode = "400",
        description = "No se pudo registrar el usuario",
        content = @Content
    )
    @PostMapping("/register")
    public ResponseEntity<User> save(
            @Valid
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Datos del usuario segun el modelo UserRequest.",
                required = true
            )
            @RequestBody UserRequest request) {

        try {
            User user = toEntity(request);

            user.setRole("ROLE_CUSTOMER");
            user.setActive(true);

            return ResponseEntity.ok(userService.save(user));

        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    @Operation(summary = "Actualizar perfil",
        description = "Requiere JWT. Solo permite actualizar el perfil cuyo email coincide con la identidad autenticada.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Perfil actualizado",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = User.class)))
    @ApiResponse(responseCode = "400", description = "Email diferente o error al actualizar",
            content = @Content)
    @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada",
            content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    @PutMapping("/profile")
    public ResponseEntity<User> update(
            @Valid
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Datos del usuario según el modelo UserRequest.",
                required = true
            )
            @RequestBody UserRequest request,
            @Parameter(hidden = true) Principal principal) {

        try {
            if (!principal.getName().equals(request.getEmail())) {
                return ResponseEntity.badRequest().build();
            }

            User user = toEntity(request);

            return ResponseEntity.ok(userService.update(user));

        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    @Operation(summary = "Consultar perfil",
            description = "Requiere JWT. Solo permite consultar el propio perfil.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Perfil solicitado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = User.class)))
    @ApiResponse(responseCode = "400", description = "El email no coincide con el usuario autenticado", content = @Content)
    @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    @GetMapping("/profile/{email}")
    public ResponseEntity<User> getProfile(@Parameter(description = "Email del usuario autenticado.") @PathVariable("email") String email, @Parameter(hidden = true) Principal principal) {
        if (principal.getName().equals(email)) {
            return ResponseEntity.ok(userService.findOne(email));
        } else {
            return ResponseEntity.badRequest().build();
        }

    }
    private User toEntity(UserRequest request) {
        User user = new User();

        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setName(request.getName());
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());

        return user;
    }
}
