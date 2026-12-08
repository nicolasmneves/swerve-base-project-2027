package frc.robot;

import org.wpilib.framework.RobotBase;

/** Não mexa aqui: só inicia o robô. */
public final class Main {
  private Main() {}

  public static void main(String... args) {
    RobotBase.startRobot(Robot::new);
  }
}
