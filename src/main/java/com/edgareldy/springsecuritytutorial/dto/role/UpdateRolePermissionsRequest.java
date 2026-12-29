package com.edgareldy.springsecuritytutorial.dto.role;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.util.Collections;
import java.util.Set;

/**
 * Permissions to grant to and revoke from a role in one call.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public record UpdateRolePermissionsRequest(

        Set<@NotNull(message = "Permission id to add must not be null") Long> add,

        Set<@NotNull(message = "Permission id to remove must not be null") Long> remove
) {

    public UpdateRolePermissionsRequest {
        add = add == null ? Set.of() : add;
        remove = remove == null ? Set.of() : remove;
    }

    @JsonIgnore
    @AssertTrue(message = "At least one permission id to add or remove is required")
    public boolean isChangeProvided() {
        return !add.isEmpty() || !remove.isEmpty();
    }

    @JsonIgnore
    @AssertTrue(message = "The same permission id must not be both added and removed")
    public boolean isAddAndRemoveDisjoint() {
        return Collections.disjoint(add, remove);
    }
}
