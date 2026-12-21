package me.whereareiam.keystone.common.delivery;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import me.whereareiam.keystone.model.Display;

/**
 * One send: the display with its values, and what it shows to all its recipients together.
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
final class Sending {
	private final OpenShowing showing = new OpenShowing();
	private final Display display;
}
