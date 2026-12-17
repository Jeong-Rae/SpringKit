    ResponseEntity<SuccessResponse> response = restTemplate.postForEntity(url, entity, SuccessResponse.class);
    if (response.getStatusCode().is5xxServerError()) {
        LOGGER.info("[sendGradingRequest] 실습서버가 정상적으로 응답하지 않습니다. url: {}", url);
        throw new BusinessException(ErrorCode.FAIL_PROCEED, HttpStatus.INTERNAL_SERVER_ERROR);
    }
    return response;
} catch (HttpServerErrorException e) {
    // 서버 오류에 대한 상세 정보 로깅
    LOGGER.error("[sendGradingRequest] Internal Server Error: {}, URL: {}", e.getResponseBodyAsString(), url);
    throw e;
} catch (ResourceAccessException e) {
    // 리소스 접근 오류에 대한 상세 정보 로깅
    LOGGER.error("[sendGradingRequest] Resource Access Error: {}, URL: {}", e.getMessage(), url);
    throw e;
}
