package frc.robot.opmodes.teleop;

import static frc.robot.constants.ElevatorConstants.HIGH_HEIGHT;

import frc.robot.Robot;
import org.wpilib.command3.sysid.SysIdRoutine.Direction;
import org.wpilib.opmode.OpMode;
import org.wpilib.opmode.Teleop;

/**
 * Coleta dados para o app SysId (os logs vão para logs/*.wpilog). SEGURE cada botão até o teste
 * parar sozinho:
 *
 * <ul>
 *   <li>Y = quase-estático subindo, B = dinâmico subindo (comece com o elevador EMBAIXO)
 *   <li>A = quase-estático descendo, X = dinâmico descendo (antes, segure LB para levar ao ALTO)
 * </ul>
 */
@Teleop(name = "Elevator SysId")
public class ElevatorSysId implements OpMode {

  public ElevatorSysId(Robot robot) {
    var controller = robot.driverController;
    var elevator = robot.elevator;
    controller.leftBumper().whileTrue(elevator.holdHeight(HIGH_HEIGHT));
    controller.y().whileTrue(elevator.sysIdQuasistatic(Direction.FORWARD));
    controller.b().whileTrue(elevator.sysIdDynamic(Direction.FORWARD));
    controller.a().whileTrue(elevator.sysIdQuasistatic(Direction.REVERSE));
    controller.x().whileTrue(elevator.sysIdDynamic(Direction.REVERSE));
  }
}
