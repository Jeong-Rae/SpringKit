class OrderCancellation {
    /** Cancel an open order. */
    void cancel() {
        cancelOrder(true);
    }

    void cancelOrder(boolean notify) {}
}
