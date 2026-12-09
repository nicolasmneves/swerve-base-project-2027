package frc.robot.opmodes.teleop;

import static frc.robot.constants.Constants.OperatorConstants.*;
import static frc.robot.constants.ElevatorConstants.HIGH_HEIGHT;
import static frc.robot.constants.ElevatorConstants.LOW_HEIGHT;
import static frc.robot.constants.ElevatorConstants.MID_HEIGHT;

import frc.robot.Robot;
import frc.robot.util.AllianceUtil;
import org.wpilib.opmode.OpMode;
import org.wpilib.opmode.Teleop;
import yams.commands3.swerve.SwerveInputStream;

/**
 * Teleop padrão (o antigo configureBindings do RobotContainer). Analógico esquerdo anda; analógico
 * direito gira (ou aponta, se HEADING_MODE). LB = trava em X. Menu (antigo Start) = zera o gyro.
 *
 * <p>Elevador: Y = alto, B = meio, A = baixo.
 */
@Teleop(name = "Main Teleop")
public class MainTeleop implements OpMode {

  public MainTeleop(Robot robot) {
    var controller = robot.driverController;
    var hid = controller.getController();
    var drivebase = robot.drivebase;

    // Analógicos -> velocidades (deadband, escala e lado da aliança já tratados).
    var driveInput =
        SwerveInputStream.of(drivebase.getSwerveDrive(), () -> -hid.getLeftY(), () -> -hid.getLeftX())
            .withDeadband(DEADBAND)
            .withScaleTranslation(TRANSLATION_SCALE)
            .withScaleRotation(ROTATION_SCALE)
            .withAllianceRelativeControl();

    if (HEADING_MODE) {
      // No vermelho o campo está "de cabeça para baixo" para o piloto: inverte a direção apontada.
      driveInput =
          driveInput
              .withControllerHeadingAxis(
                  () -> -hid.getRightX() * (AllianceUtil.isRed() ? -1 : 1),
                  () -> -hid.getRightY() * (AllianceUtil.isRed() ? -1 : 1))
              .withHeadingControl(() -> true);
    } else {
      driveInput = driveInput.withControllerRotationAxis(() -> -hid.getRightX());
    }

    final var input = driveInput;
    drivebase.setDefaultCommand(
        drivebase
            .run(coroutine -> {
              while (true) {
                drivebase.driveFieldOriented(input.get());
                coroutine.yield();
              }
            })
            .named("Drive"));

    controller.leftBumper().whileTrue(drivebase.lock());
    controller.menu().onTrue(drivebase.zeroGyro());

    // ---- Subsystems: ligue os botões deles aqui ----

    // Elevador: Y = alto, B = meio, A = baixo (fica lá até apertar outro)
    controller.y().onTrue(robot.elevator.holdHeight(HIGH_HEIGHT));
    controller.b().onTrue(robot.elevator.holdHeight(MID_HEIGHT));
    controller.a().onTrue(robot.elevator.holdHeight(LOW_HEIGHT));
  }
}
