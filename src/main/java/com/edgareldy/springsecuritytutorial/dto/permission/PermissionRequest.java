package com.edgareldy.springsecuritytutorial.dto.permission;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

/**
 * Payload accepted by {@code POST /api/permissions}.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
public record PermissionRequest(

        @NotBlank(message = "Resource must not be blank")
        @Size(max = 50, message = "Resource must be at most 50 characters long")
        String resource,

        @NotBlank(message = "Action must not be blank")
        @Size(max = 50, message = "Action must be at most 50 characters long")
        String action
) {

    public PermissionRequest {
        resource = resource == null ? null : resource.trim();
        action = action == null ? null : action.trim();
    }
}
