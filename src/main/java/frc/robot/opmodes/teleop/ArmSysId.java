package frc.robot.opmodes.teleop;

import static frc.robot.constants.ArmConstants.INTAKE_ANGLE;

import frc.robot.Robot;
import org.wpilib.command3.sysid.SysIdRoutine.Direction;
import org.wpilib.opmode.OpMode;
import org.wpilib.opmode.Teleop;

/**
 * Coleta dados para o app SysId (logs em logs/*.wpilog). SEGURE cada botão até o teste parar:
 *
 * <ul>
 *   <li>Y = quase-estático subindo, B = dinâmico subindo (antes, segure LB para levar à COLETA)
 *   <li>A = quase-estático descendo, X = dinâmico descendo (comece com o braço GUARDADO, em pé)
 * </ul>
 */
@Teleop(name = "Arm SysId")
public class ArmSysId implements OpMode {

  public ArmSysId(Robot robot) {
    var controller = robot.driverController;
    var arm = robot.arm;
    controller.leftBumper().whileTrue(arm.holdAngle(INTAKE_ANGLE));
    controller.y().whileTrue(arm.sysIdQuasistatic(Direction.FORWARD));
    controller.b().whileTrue(arm.sysIdDynamic(Direction.FORWARD));
    controller.a().whileTrue(arm.sysIdQuasistatic(Direction.REVERSE));
    controller.x().whileTrue(arm.sysIdDynamic(Direction.REVERSE));
  }
}
