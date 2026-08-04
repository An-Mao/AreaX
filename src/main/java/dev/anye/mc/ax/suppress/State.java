package dev.anye.mc.ax.suppress;

public enum State {
	CLOSED(0),
	DETECT(1),
	LEVEL_1(2),
	LEVEL_2(3),
	LEVEL_3(4),
	DONE(9);
	private final int stage;

	State(int i) {
		this.stage = i;
	}

	public int getStage() {
		return stage;
	}

	public static State fromInt(int s) {
		for (State state : State.values()) {
			if (state.stage == s) {
				return state;
			}
		}
		return DETECT;
	}
}
