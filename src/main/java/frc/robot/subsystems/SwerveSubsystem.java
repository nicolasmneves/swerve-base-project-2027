package frc.robot.subsystems;

import static frc.robot.constants.Constants.DrivebaseConstants.*;

import choreo.trajectory.SwerveSample;
import choreo.trajectory.Trajectory;
import frc.robot.util.AllianceUtil;
import java.io.File;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.system.Filesystem;
import org.wpilib.system.Timer;
import swervelib.commands3.SwerveParser;
import yams.commands3.config.SmartMotorControllerConfig;
import yams.commands3.config.SwerveDriveConfig;
import yams.commands3.swerve.SwerveDrive;
import yams.core.telemetry.enums.TelemetryVerbosity;

/**
 * Swerve + odometria. Quem monta tudo é o YAGSL, lendo os JSON de src/main/deploy/swerve/base: lá
 * estão os IDs dos motores, onde cada módulo fica, as reduções e os PIDs dos módulos.
 *
 * <p>Para um robô novo, normalmente só os JSON mudam; esta classe continua igual.
 */
public class SwerveSubsystem implements Mechanism {

  private final SwerveDrive swerveDrive;

  // Correção usada pelo followTrajectory(): erro entre onde o robô ESTÁ e onde a trajetória diz
  // que DEVERIA estar.
  private final PIDController xController = new PIDController(TRAJECTORY_TRANSLATION_KP, 0, 0);
  private final PIDController yController = new PIDController(TRAJECTORY_TRANSLATION_KP, 0, 0);
  private final PIDController headingController = new PIDController(TRAJECTORY_ROTATION_KP, 0, 0);

  public SwerveSubsystem() {
    headingController.enableContinuousInput(-Math.PI, Math.PI); // 179° e -179° estão a 2°

    var driveConfig =
        new SwerveDriveConfig()
            .withStartingPose(SIM_STARTING_POSE)
            .withMechanism(this)
            .withTranslationController(new PIDController(DRIVE_TO_POSE_TRANSLATION_KP, 0, 0))
            .withRotationController(new PIDController(DRIVE_TO_POSE_ROTATION_KP, 0, 0))
            .withTelemetry("Swerve", TelemetryVerbosity.HIGH);

    // A config "base" dos 8 motores; o YAGSL coloca o resto (do JSON) por cima.
    var motorConfig = new SmartMotorControllerConfig(this).withSimulationPeriod(SIM_PERIOD);

    File directory = new File(Filesystem.getDeployDirectory(), "swerve/base");
    swerveDrive = SwerveParser.createSwerveDrive(directory, driveConfig, motorConfig);
  }

  /** O SwerveDrive do YAMS (o SwerveInputStream precisa dele). */
  public SwerveDrive getSwerveDrive() {
    return swerveDrive;
  }

  /** Anda com estas velocidades em relação ao CAMPO (+x = para o lado vermelho). */
  public void driveFieldOriented(ChassisVelocities velocity) {
    swerveDrive.setFieldRelativeChassisSpeeds(velocity);
  }

  /** Para o robô. */
  public void stop() {
    driveFieldOriented(new ChassisVelocities(0, 0, 0));
  }

  /** Trava as rodas em "X": fica difícil de empurrar. Segue travado até ser cancelado. */
  public Command lock() {
    return run(coroutine -> {
          while (true) {
            swerveDrive.lockPose();
            coroutine.yield();
          }
        })
        .named("Lock");
  }

  /** Faz a direção para onde o robô está virado virar a "frente" do campo. */
  public Command zeroGyro() {
    return run(coroutine -> swerveDrive.zeroOdometryHeading()).named("Zero Gyro");
  }

  /**
   * Vai DIRETO (linha reta, sem desviar de nada) até a pose e TERMINA quando chegar dentro da
   * tolerância. Bom para ajustes curtos (alinhar com um alvo).
   */
  public Command driveToPose(Pose2d pose) {
    return swerveDrive.driveToPose(pose, POSITION_TOLERANCE, ANGLE_TOLERANCE);
  }

  /**
   * Segue uma trajetória do Choreo do começo ao fim e TERMINA quando o tempo dela acaba. No lado
   * vermelho a trajetória é espelhada automaticamente.
   */
  public Command followTrajectory(Trajectory<SwerveSample> trajectory) {
    return run(coroutine -> {
          boolean isRed = AllianceUtil.isRed();
          var timer = Timer.createStarted();
          while (timer.get() < trajectory.getTotalTime()) {
            trajectory.sampleAt(timer.get(), isRed).ifPresent(this::followSample);
            coroutine.yield();
          }
          stop();
        })
        .named("Follow " + trajectory.name());
  }

  /** Velocidade planejada pelo Choreo (feedforward) + correção do PID (feedback). */
  private void followSample(SwerveSample sample) {
    Pose2d pose = getPose();
    driveFieldOriented(
        new ChassisVelocities(
            sample.vx + xController.calculate(pose.getX(), sample.x),
            sample.vy + yController.calculate(pose.getY(), sample.y),
            sample.omega
                + headingController.calculate(pose.getRotation().getRadians(), sample.heading)));
  }

  /** Diz para a odometria "você está AQUI" (ex.: no começo do autônomo). */
  public void resetOdometry(Pose2d pose) {
    swerveDrive.resetOdometry(pose);
  }

  /** Onde o robô acha que está (odometria). */
  public Pose2d getPose() {
    return swerveDrive.getPose();
  }

  /** Chamado pelo Robot.robotPeriodic(): odometria + telemetria. */
  public void periodic() {
    swerveDrive.updateTelemetry();
  }

  /** Chamado a cada 1 ms na simulação. */
  public void simulationPeriodic() {
    swerveDrive.simIterate();
  }
}
