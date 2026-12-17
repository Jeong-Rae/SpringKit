@Entity
@Table
@IdClass(ItemSiteId.class)
public class ItemSite {

	@Id @ManyToOne private Item item;
	@Id @ManyToOne private Site site;

	public ItemSite() {}

	public ItemSite(Item item, Site site) {
		this.item = item;
		this.site = site;
	}
}
