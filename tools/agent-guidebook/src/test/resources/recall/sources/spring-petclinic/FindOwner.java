@ModelAttribute("owner")
public Owner findOwner(@PathVariable(name = "ownerId", required = false) Integer ownerId) {
	return ownerId == null ? new Owner()
			: this.owners.findById(ownerId)
				.orElseThrow(() -> new IllegalArgumentException("Owner not found with id: " + ownerId
						+ ". Please ensure the ID is correct " + "and the owner exists in the database."));
}
