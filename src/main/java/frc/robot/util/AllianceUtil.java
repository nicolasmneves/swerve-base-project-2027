package frc.robot.util;

import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchState;

/** Atalhos para saber de que lado o robô está. Sem informação da DS, assume AZUL. */
public final class AllianceUtil {
  private AllianceUtil() {}

  public static boolean isRed() {
    return MatchState.getAlliance().orElse(Alliance.BLUE) == Alliance.RED;
  }
}
