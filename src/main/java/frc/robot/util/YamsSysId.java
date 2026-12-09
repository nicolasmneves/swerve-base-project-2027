package frc.robot.util;

import static org.wpilib.units.Units.Volts;

import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.command3.sysid.SysIdRoutine;
import org.wpilib.sysid.SysIdRoutineLog;
import org.wpilib.units.measure.Voltage;
import yams.core.motorcontrollers.SmartMotorController;

/**
 * SysId pronto para QUALQUER subsystem do YAMS (elevador, braço, shooter...).
 *
 * <p>Escrevemos UMA vez e usamos em todos: <code>new YamsSysId(motor, this, "elevator", config)
 * </code>. Um bug consertado aqui (como o da tensão na simulação) fica consertado em todos.
 */
public class YamsSysId {
  private final SmartMotorController motor;
  private final String name;
  private final boolean linear;
  private final SysIdRoutine routine;

  /** A última tensão que mandamos (o motor.getVoltage() não é confiável na simulação). */
  private Voltage lastVoltage = Volts.of(0);

  /**
   * @param motor o SmartMotorController do YAMS
   * @param mechanism o subsystem dono do motor (o teste "pega" ele, como um requirement)
   * @param name o nome do motor no log (ex.: "elevator")
   * @param config rampa, degrau e tempo dos testes
   */
  public YamsSysId(
      SmartMotorController motor, Mechanism mechanism, String name, SysIdRoutine.Config config) {
    this.motor = motor;
    this.name = name;
    // Tem circunferência configurada? Então anda em METROS (elevador). Senão, GIRA (braço).
    this.linear = motor.getConfig().getMechanismCircumference().isPresent();
    this.routine =
        new SysIdRoutine(config, new SysIdRoutine.SysIdMechanism(this::drive, this::log, mechanism));
  }

  /** "Como DAR tensão": o SysId chama a cada ciclo. */
  private void drive(Voltage volts) {
    motor.stopClosedLoopController();
    motor.setVoltage(volts);
    lastVoltage = volts;
  }

  /** "Como ANOTAR": o SysId chama a cada ciclo. */
  private void log(SysIdRoutineLog log) {
    var entry = log.motor(name).voltage(lastVoltage);
    if (linear) {
      entry
          .linearPosition(motor.getMeasurementPosition())
          .linearVelocity(motor.getMeasurementVelocity());
    } else {
      entry
          .angularPosition(motor.getMechanismPosition())
          .angularVelocity(motor.getMechanismVelocity());
    }
  }

  /** Teste quase-estático: tensão subindo devagar. */
  public Command quasistatic(SysIdRoutine.Direction direction) {
    return routine.quasistatic(direction);
  }

  /** Teste dinâmico: tensão em degrau. */
  public Command dynamic(SysIdRoutine.Direction direction) {
    return routine.dynamic(direction);
  }
}
