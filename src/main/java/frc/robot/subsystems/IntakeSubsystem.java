package frc.robot.subsystems;

import static frc.robot.constants.IntakeConstants.*;
import static org.wpilib.units.Units.Amps;
import static org.wpilib.units.Units.RotationsPerSecond;
import static org.wpilib.units.Units.Seconds;
import static org.wpilib.units.Units.Volts;

import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.command3.Trigger;
import org.wpilib.framework.RobotBase;
import org.wpilib.hardware.bus.CANPort;
import org.wpilib.hardware.discrete.DigitalInput;
import org.wpilib.math.system.DCMotor;
import org.wpilib.simulation.DIOSim;
import org.wpilib.units.measure.Voltage;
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
 * Intake de rolete + sensor de peça (beam break ou outro sensor digital). O rolete roda em TENSÃO
 * (malha aberta): intake não precisa de velocidade exata, precisa de força para puxar a peça.
 *
 * <p>Os valores ficam em IntakeConstants.
 */
public class IntakeSubsystem implements Mechanism {

  private final SmartMotorController motor =
      new SparkWrapper(
          new SparkMax(CANPort.CAN_S0, MOTOR_ID, MotorType.kBrushless),
          DCMotor.getNeo550(1),
          new SmartMotorControllerConfig(this)
              .withControlMode(ControlMode.OPEN_LOOP)
              .withGearing(new MechanismGearing(GearBox.fromReductionStages(GEAR_RATIO)))
              .withMomentOfInertia(ROLLER_RADIUS, ROLLER_MASS)
              .withMotorInverted(MOTOR_INVERTED)
              .withZeroPower(MotorMode.COAST)
              .withStatorCurrentLimit(Amps.of(CURRENT_LIMIT))
              .withTelemetry("IntakeMotor", TelemetryVerbosity.HIGH));

  /** O YAMS trata o rolete como um "volante" (FlyWheel): dá a telemetria e a física simulada. */
  private final FlyWheel roller =
      new FlyWheel(new FlyWheelConfig().withTelemetry("Intake", TelemetryVerbosity.HIGH), motor);

  private final DigitalInput sensor = new DigitalInput(SENSOR_PORT);

  /** Verdadeiro enquanto o sensor vê uma peça (dá para ligar em botões: hasPiece.onTrue(...)). */
  public final Trigger hasPiece = new Trigger(this::hasPiece);

  private Voltage appliedVoltage = Volts.of(0);

  public IntakeSubsystem() {
    // Sem nenhum comando usando o intake, o rolete fica parado.
    setDefaultCommand(runVoltage(Volts.of(0), "Intake Stopped"));
  }

  /** O sensor está vendo uma peça? */
  public boolean hasPiece() {
    return sensor.get() == SENSOR_VALUE_WITH_PIECE;
  }

  /** Gira para dentro até o sensor ver a peça e TERMINA. Se já tem peça, termina na hora. */
  public Command collect() {
    return run(coroutine -> {
          while (!hasPiece()) {
            setVoltage(COLLECT_VOLTAGE);
            coroutine.yield();
          }
          setVoltage(Volts.of(0));
        })
        .named("Collect");
  }

  /** Gira para fora enquanto o comando rodar (use com whileTrue). */
  public Command eject() {
    return runVoltage(EJECT_VOLTAGE, "Eject");
  }

  /**
   * Empurra a peça para frente (ex.: para dentro do shooter) até o sensor parar de vê-la, gira mais
   * um pouquinho para garantir e TERMINA.
   */
  public Command feed() {
    return run(coroutine -> {
          while (hasPiece()) {
            setVoltage(FEED_VOLTAGE);
            coroutine.yield();
          }
          setVoltage(FEED_VOLTAGE);
          coroutine.wait(FEED_EXTRA_TIME);
          setVoltage(Volts.of(0));
        })
        .named("Feed");
  }

  /** Gira com esta tensão enquanto o comando rodar (positivo = para dentro). */
  public Command runVoltage(Voltage voltage, String name) {
    return run(coroutine -> {
          while (true) {
            setVoltage(voltage);
            coroutine.yield();
          }
        })
        .named(name);
  }

  private void setVoltage(Voltage voltage) {
    appliedVoltage = voltage;
    motor.setVoltage(voltage);
  }

  /** Velocidade do rolete em rotações por segundo (positivo = para dentro). */
  public double getVelocityRps() {
    return roller.getSpeed().in(RotationsPerSecond);
  }

  /** Chamado pelo Robot.robotPeriodic(): telemetria. */
  public void periodic() {
    roller.updateTelemetry();
  }

  // ---- Simulação: não existe peça de verdade, então fingimos uma ----
  private final DIOSim sensorSim = RobotBase.isSimulation() ? new DIOSim(sensor) : null;
  private boolean simHasPiece = false;
  private double simSpinTime = 0;

  /**
   * Chamado pela simulação a cada 20 ms. Sem peça: girar para DENTRO por SIM_TIME_TO_GRAB "pega" uma
   * peça. Com peça: girar para qualquer lado por SIM_TIME_TO_RELEASE "solta" a peça.
   */
  public void simulationPeriodic() {
    roller.simIterate();
    double volts = appliedVoltage.in(Volts);
    boolean spinningRightWay = simHasPiece ? Math.abs(volts) > 1 : volts > 1;
    simSpinTime = spinningRightWay ? simSpinTime + 0.02 : 0;
    var limit = simHasPiece ? SIM_TIME_TO_RELEASE : SIM_TIME_TO_GRAB;
    if (simSpinTime >= limit.in(Seconds)) {
      simHasPiece = !simHasPiece;
      simSpinTime = 0;
    }
    sensorSim.setValue(simHasPiece ? SENSOR_VALUE_WITH_PIECE : !SENSOR_VALUE_WITH_PIECE);
  }
}
