@Modifying(clearAutomatically = true)
@Query("update BusinessObject b set b.data = upper(b.data), b.lastModifiedBy = :#{#security.principal}, b.lastModifiedDate = :#{new java.util.Date()}")
void modifyDataWithRecordingSecurityContext();
