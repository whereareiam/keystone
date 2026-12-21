package me.whereareiam.keystone;

import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The kinds of parts a messenger shows: chat, action bar, title, boss bar and sound, and those added by an owner, such
 * as an addon that shows texts as dialogs. An owner's kinds are taken away with the owner.
 * <p>
 * A kind is added before the display files that name it are read, and taken away after them:
 * <pre>{@code
 * messenger.parts().add("dialogs", new DialogKind(dialogs));                 // enable()
 * messenger.displays().add("dialogs", folder.resolve("display.yml"));
 *
 * messenger.displays().remove("dialogs");                                    // disable()
 * messenger.parts().remove("dialogs");
 * }</pre>
 */
public interface Parts {
	/**
	 * Adds a kind of part.
	 *
	 * @param owner the owner, such as the addon's name
	 * @param kind  the kind
	 * @throws IllegalArgumentException when a kind of the same name is there already, or one that shows the same parts
	 */
	void add(@NotNull String owner, @NotNull PartKind<?, ?> kind);

	/**
	 * Takes away every kind an owner added. Keystone's own kinds stay.
	 *
	 * @param owner the owner
	 */
	void remove(@NotNull String owner);

	/**
	 * Returns every kind, Keystone's own first, then the added ones in the order they were added. A display read from
	 * a file shows its parts in this order.
	 *
	 * @return the kinds
	 */
	@NotNull List<PartKind<?, ?>> kinds();

	/**
	 * Returns the kind that shows a part.
	 *
	 * @param part the part
	 * @return its kind
	 * @throws IllegalArgumentException when no kind shows parts of its class, such as after its owner was removed
	 */
	@NotNull PartKind<?, ?> of(@NotNull Part part);
}
