package sand.controllermapper.mapping;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A set of rows, one for each way of playing. */
public final class Profile {
	/** Kept as it is however the profiles are put in order or named: what a special row points to. */
	public String id = newId();
	public String name = "";
	public List<Role> roles = new ArrayList<>();

	public Profile() {
	}

	public Profile(String name, List<Role> roles) {
		this.name = name;
		this.roles = roles;
	}

	public Profile copy(String newName) {
		List<Role> copied = new ArrayList<>();
		for (Role role : roles) {
			copied.add(role.copy());
		}
		return new Profile(newName, copied);
	}

	private static String newId() {
		return UUID.randomUUID().toString();
	}

	public void repair() {
		if (id == null || id.isBlank()) {
			id = newId();
		}
		if (name == null) {
			name = "";
		}
		if (roles == null) {
			roles = new ArrayList<>();
		}
		roles.removeIf(role -> role == null);
		roles.forEach(Role::repair);
	}
}
