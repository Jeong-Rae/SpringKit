class OrderSubmission {
    String submit(boolean market) {
        return market ? "market" : "limit";
    }
}
