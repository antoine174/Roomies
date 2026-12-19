package com.rommies.email;

public interface EmailTemplate<T> {
    EmailType type();

    EmailContent build(T input);
}
