@GetMapping("stages/{stage_id}")
public ResponseEntity<StageResponse> getStageInfoById(@PathVariable(value = "stage_id") Long stageId) {
    StageResponse response = StageConverter.convert(stageSearchService.getStageById(stageId));

    return ResponseEntity.status(HttpStatus.OK).body(response);
}
