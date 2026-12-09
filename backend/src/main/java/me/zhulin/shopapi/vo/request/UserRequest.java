package me.zhulin.shopapi.vo.request;

import lombok.Data;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
public class UserRequest {

    @NotEmpty
    private String email;

    @NotEmpty
    @Size(min = 3)
    @Schema(accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;

    @NotEmpty
    private String name;

    @NotEmpty
    private String phone;

    @NotEmpty
    private String address;
}