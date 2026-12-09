package frc.robot.subsystems;

import static frc.robot.constants.ElevatorConstants.*;
import static org.wpilib.units.Units.Amps;

import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import frc.robot.util.YamsSysId;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.command3.sysid.SysIdRoutine;
import org.wpilib.hardware.bus.CANPort;
import org.wpilib.math.controller.ElevatorFeedforward;
import org.wpilib.math.system.DCMotor;
import org.wpilib.units.measure.Distance;
import yams.commands3.config.SmartMotorControllerConfig;
import yams.commands3.mechanisms.Elevator;
import yams.core.gearing.GearBox;
import yams.core.gearing.MechanismGearing;
import yams.core.mechanisms.config.ElevatorConfig;
import yams.core.motorcontrollers.SmartMotorController;
import yams.core.motorcontrollers.enums.ControlMode;
import yams.core.motorcontrollers.enums.MotorMode;
import yams.core.motorcontrollers.local.SparkWrapper;
import yams.core.telemetry.enums.TelemetryVerbosity;

/**
 * Elevador com YAMS: PID + perfil trapezoidal + feedforward + soft limits + simulação física, tudo a
 * partir de UMA configuração. Os valores ficam em ElevatorConstants.
 *
 * <p>Trocar de motor: troque o SparkWrapper/SparkMax por TalonFXWrapper/TalonFX (Kraken) e o
 * DCMotor.getNEO por DCMotor.getKrakenX60. O resto continua igual.
 */
public class ElevatorSubsystem implements Mechanism {

  private final SmartMotorController motor =
      new SparkWrapper(
          new SparkMax(CANPort.CAN_S0, MOTOR_ID, MotorType.kBrushless),
          DCMotor.getNEO(MOTOR_COUNT),
          new SmartMotorControllerConfig(this)
              .withControlMode(ControlMode.CLOSED_LOOP)
              .withGearing(new MechanismGearing(GearBox.fromReductionStages(GEAR_RATIO)))
              .withMechanismCircumference(DRUM_CIRCUMFERENCE)
              .withClosedLoopController(KP, 0, KD)
              .withTrapezoidalProfile(MAX_VELOCITY, MAX_ACCELERATION)
              .withFeedforward(new ElevatorFeedforward(KS, KG, KV, KA))
              .withSoftLimits(MIN_HEIGHT, MAX_HEIGHT)
              .withStartingPosition(LOW_HEIGHT)
              .withZeroPower(MotorMode.BRAKE)
              .withStatorCurrentLimit(Amps.of(CURRENT_LIMIT))
              .withTelemetry("ElevatorMotor", TelemetryVerbosity.HIGH));

  private final Elevator elevator =
      new Elevator(
          new ElevatorConfig()
              .withCarriageWeight(CARRIAGE_MASS)
              .withHardLimits(MIN_HEIGHT, MAX_HEIGHT)
              .withTelemetry("Elevator", TelemetryVerbosity.HIGH),
          motor);

  private final YamsSysId sysId =
      new YamsSysId(
          motor,
          this,
          "elevator",
          SysIdRoutine.Config.useDataLog(SYSID_RAMP_RATE, SYSID_STEP_VOLTAGE, SYSID_TIMEOUT));

  public ElevatorSubsystem() {
    // Sem nenhum comando usando o elevador, ele volta para baixo e fica segurando.
    setDefaultCommand(holdHeight(LOW_HEIGHT));
  }

  /** Vai para a altura e FICA lá segurando (não termina sozinho: use em botões/whileTrue). */
  public Command holdHeight(Distance height) {
    return elevator.setHeight(height);
  }

  /** Vai para a altura e TERMINA quando chegar (use em sequências/autônomo). */
  public Command goToHeight(Distance height) {
    return elevator.runTo(height, TOLERANCE);
  }

  public Distance getHeight() {
    return elevator.getHeight();
  }

  /** Está dentro da tolerância dessa altura? */
  public boolean atHeight(Distance height) {
    return getHeight().isNear(height, TOLERANCE);
  }

  /** SysId quase-estático (tensão subindo devagar). Segure o botão; solte para parar. */
  public Command sysIdQuasistatic(SysIdRoutine.Direction direction) {
    return sysId.quasistatic(direction);
  }

  /** SysId dinâmico (degrau de tensão). Segure o botão; solte para parar. */
  public Command sysIdDynamic(SysIdRoutine.Direction direction) {
    return sysId.dynamic(direction);
  }

  /** Chamado pelo Robot.robotPeriodic(): telemetria. */
  public void periodic() {
    elevator.updateTelemetry();
  }

  /** Chamado pela simulação: avança a física. */
  public void simulationPeriodic() {
    elevator.simIterate();
  }
}
