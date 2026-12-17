public BusinessException(ErrorCode errorCode, HttpStatus httpStatus, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
    super(errorCode.getMessage(), cause, enableSuppression, writableStackTrace);
    this.httpStatus = httpStatus;
    this.errorCode = errorCode;
    this.detail = cause.getMessage();
}
