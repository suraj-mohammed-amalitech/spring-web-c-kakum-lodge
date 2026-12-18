package com.kakum.lodge.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller whose unreadable input (a body that is not JSON, a value of the wrong type) is
 * answered with the field at fault, by {@link NewEndpointsExceptionHandler}. Every new controller
 * carries it. The front desk's controllers do not, so their answers stay as they were.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FieldLevelErrors {}
