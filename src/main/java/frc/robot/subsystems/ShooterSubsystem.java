package frc.robot.subsystems;

import static frc.robot.constants.ShooterConstants.*;
import static org.wpilib.units.Units.Amps;
import static org.wpilib.units.Units.RPM;
import static org.wpilib.units.Units.Volts;

import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.hardware.bus.CANPort;
import org.wpilib.math.controller.SimpleMotorFeedforward;
import org.wpilib.math.system.DCMotor;
import org.wpilib.units.measure.AngularVelocity;
import yams.commands3.config.SmartMotorControllerConfig;
import yams.commands3.mechanisms.FlyWheel;
import yams.core.gearing.GearBox;
import yams.core.gearing.MechanismGearing;
import yams.core.mechanisms.config.FlyWheelConfig;
import yams.core.motorcontrollers.SmartMotorController;
import yams.core.motorcontrollers.enums.ControlMode;
import yams.core.motorcontrollers.enums.MotorMode;
import yams.core.motorcontrollers.local.SparkWrapper;
import yams.core.telemetry.enums.TelemetryVerbosity;

/**
 * Shooter de volante (flywheel) com controle de VELOCIDADE: feedforward (kV: quantos volts para cada
 * RPM) + PID (corrige quando a peça passa e o volante perde velocidade). Os valores ficam em
 * ShooterConstants.
 *
 * <p>Trocar de motor: troque o SparkWrapper/SparkMax por TalonFXWrapper/TalonFX (Kraken) e o
 * DCMotor.getNEO por DCMotor.getKrakenX60. O resto continua igual.
 */
public class ShooterSubsystem implements Mechanism {

  private final SmartMotorController motor =
      new SparkWrapper(
          new SparkMax(CANPort.CAN_S0, MOTOR_ID, MotorType.kBrushless),
          DCMotor.getNEO(MOTOR_COUNT),
          new SmartMotorControllerConfig(this)
              .withControlMode(ControlMode.CLOSED_LOOP)
              .withGearing(new MechanismGearing(GearBox.fromReductionStages(GEAR_RATIO)))
              .withMomentOfInertia(WHEEL_RADIUS, WHEEL_MASS)
              .withClosedLoopController(KP, 0, 0)
              .withFeedforward(new SimpleMotorFeedforward(KS, KV, KA))
              .withMotorInverted(MOTOR_INVERTED)
              .withZeroPower(MotorMode.COAST) // volante pesado: deixa parar sozinho
              .withStatorCurrentLimit(Amps.of(CURRENT_LIMIT))
              .withTelemetry("ShooterMotor", TelemetryVerbosity.HIGH));

  private final FlyWheel flywheel =
      new FlyWheel(
          new FlyWheelConfig()
              .withDiameter(WHEEL_RADIUS.times(2))
              .withTelemetry("Shooter", TelemetryVerbosity.HIGH),
          motor);

  public ShooterSubsystem() {
    // Sem nenhum comando usando o shooter, ele DESLIGA (sem frear: o volante para sozinho).
    setDefaultCommand(
        run(coroutine -> {
              motor.stopClosedLoopController();
              while (true) {
                motor.setVoltage(Volts.of(0));
                coroutine.yield();
              }
            })
            .named("Shooter Off"));
  }

  /** Gira nesta velocidade e FICA girando (use com whileTrue, ou durante uma sequência). */
  public Command spin(AngularVelocity velocity) {
    return flywheel.run(velocity);
  }

  /** Acelera até a velocidade e TERMINA quando chegar (use antes de alimentar a peça). */
  public Command spinUp(AngularVelocity velocity) {
    return flywheel.runTo(velocity, TOLERANCE);
  }

  /** Está dentro da tolerância dessa velocidade? (pronto para atirar) */
  public boolean atSpeed(AngularVelocity velocity) {
    return flywheel.isNear(velocity, TOLERANCE);
  }

  public AngularVelocity getVelocity() {
    return flywheel.getSpeed();
  }

  /** Velocidade em RPM (para telemetria e testes). */
  public double getRpm() {
    return getVelocity().in(RPM);
  }

  /** Chamado pelo Robot.robotPeriodic(): telemetria. */
  public void periodic() {
    flywheel.updateTelemetry();
  }

  /** Chamado pela simulação: avança a física. */
  public void simulationPeriodic() {
    flywheel.simIterate();
  }
}
