@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = AuthenticationController.class)
class AuthenticationExceptionHandler {
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    private ResponseEntity<BasicResponse> handleArgumentTypeMismatch(MethodArgumentTypeMismatchException exception) {
        ErrorCode errorCode = errorCodeFor(exception);
        BusinessException error = new BusinessException(errorCode, HttpStatus.BAD_REQUEST);

        return ResponseEntity.badRequest().body(BasicResponse.of(error));
    }

    private ErrorCode errorCodeFor(MethodArgumentTypeMismatchException exception) {
        if (exception.getRequiredType() != Provider.class) {
            return ErrorCode.INVALID_REQUEST_PARAMETER;
        }

        return switch (exception.getName()) {
            case "provider" -> ErrorCode.INVALID_OAUTH_PROVIDER;
            default -> ErrorCode.INVALID_REQUEST_PARAMETER;
        };
    }
}
