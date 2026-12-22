package me.whereareiam.keystone.common.delivery;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import me.whereareiam.keystone.type.part.Part;

/**
 * A part a recipient could not see yet, with the send it belongs to: when its kind later says it cannot be shown at
 * all, the send tells which other parts the recipient was shown anyway. One that stays is kept when its send is closed.
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
final class Waiting {
	private final Sending sending;
	private final Part part;
	private final boolean stays;
}
