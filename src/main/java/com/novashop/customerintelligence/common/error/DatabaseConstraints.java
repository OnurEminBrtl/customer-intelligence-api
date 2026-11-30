package com.novashop.customerintelligence.common.error;

import org.hibernate.exception.ConstraintViolationException;

public final class DatabaseConstraints {
    private DatabaseConstraints() {
    }

    public static boolean isViolation(Throwable exception, String constraintName) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException constraint
                    && constraintName.equals(constraint.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
