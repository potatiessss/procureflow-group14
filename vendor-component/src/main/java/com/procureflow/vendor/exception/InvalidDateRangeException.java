package com.procureflow.vendor.exception;

import java.time.LocalDate;

public class InvalidDateRangeException extends IllegalArgumentException {

    public InvalidDateRangeException(LocalDate from, LocalDate to) {
        super("Report end date " + to + " is before start date " + from);
    }
}
