@Entity
public class EntityWithAssignedId implements Persistable<UUID> {

	private @Id UUID id = UUID.randomUUID();

	private @Transient boolean isNew = true;

	@Override
	public UUID getId() {
		return id;
	}

	@Override
	public boolean isNew() {
		return isNew;
	}

	@PrePersist
	@PostLoad
	public void markNotNew() {
		this.isNew = false;
	}
}
