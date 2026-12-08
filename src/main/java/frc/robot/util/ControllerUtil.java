package frc.robot.util;

import static org.wpilib.units.Units.Seconds;

import org.wpilib.command3.Command;
import org.wpilib.driverstation.GenericHID.RumbleType;
import org.wpilib.driverstation.XboxController;

/** Atalhos para o controle do piloto. */
public final class ControllerUtil {
  private ControllerUtil() {}

  /** Vibra o controle por alguns segundos (não usa nenhum subsystem). */
  public static Command rumble(XboxController hid, double seconds) {
    return Command.noRequirements(coroutine -> {
          hid.setRumble(RumbleType.LEFT_RUMBLE, 1);
          hid.setRumble(RumbleType.RIGHT_RUMBLE, 1);
          coroutine.wait(Seconds.of(seconds));
          hid.setRumble(RumbleType.LEFT_RUMBLE, 0);
          hid.setRumble(RumbleType.RIGHT_RUMBLE, 0);
        })
        .named("Rumble");
  }
}
