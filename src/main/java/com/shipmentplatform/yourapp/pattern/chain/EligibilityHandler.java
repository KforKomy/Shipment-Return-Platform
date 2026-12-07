package com.shipmentplatform.yourapp.pattern.chain;

public abstract class EligibilityHandler {

    protected EligibilityHandler next;

    public EligibilityHandler setNext(EligibilityHandler next) {
        this.next = next;
        return next;
    }

    public abstract void handle(EligibilityContext context);

    protected void passToNext(EligibilityContext context) {
        if (this.next != null) {
            this.next.handle(context);
        }
    }
}