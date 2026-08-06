package com.financeadvisor.util;

import com.financeadvisor.entity.User;
import com.financeadvisor.entity.UserOwned;
import com.financeadvisor.exception.ResourceNotFoundException;

import java.util.Optional;

public final class EntityLookup {

    private EntityLookup() {
    }

    public static <T> T require(Optional<T> entity, String notFoundMessage) {
        return entity.orElseThrow(() -> new ResourceNotFoundException(notFoundMessage));
    }

    public static <T extends UserOwned> T requireOwnedBy(Optional<T> entity, User user, String notFoundMessage) {
        return require(entity.filter(item -> item.getUser().getId().equals(user.getId())), notFoundMessage);
    }
}
