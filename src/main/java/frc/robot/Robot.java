package frc.robot;

import static org.wpilib.units.Units.Seconds;

import frc.robot.constants.Constants.DrivebaseConstants;
import frc.robot.constants.Constants.OperatorConstants;
import frc.robot.subsystems.ElevatorSubsystem;
import frc.robot.subsystems.SwerveSubsystem;
import org.wpilib.command3.Scheduler;
import org.wpilib.command3.button.CommandXboxController;
import org.wpilib.framework.OpModeRobot;
import org.wpilib.system.Notifier;

/**
 * O "dono" dos subsystems (o antigo RobotContainer). Em 2027 os opmodes (@Teleop / @Autonomous em
 * frc.robot.opmodes) recebem este Robot no construtor e ligam botões e rotinas.
 *
 * <p>PARA ADICIONAR UM SUBSYSTEM: crie o campo aqui, chame o periodic() dele no robotPeriodic() e o
 * simulationPeriodic() dele no updateSimulation().
 */
public class Robot extends OpModeRobot {
  public final SwerveSubsystem drivebase = new SwerveSubsystem();
  public final ElevatorSubsystem elevator = new ElevatorSubsystem();

  public final CommandXboxController driverController =
      new CommandXboxController(OperatorConstants.DRIVER_CONTROLLER_PORT);

  /** Física simulada dos subsystems (a cada 20 ms). */
  private final Notifier simNotifier = new Notifier(this::updateSimulation);

  /** O swerve simula num relógio MAIS RÁPIDO (1 ms), separado dos outros. */
  private final Notifier swerveSimNotifier = new Notifier(drivebase::simulationPeriodic);

  public Robot() {}

  @Override
  public void robotPeriodic() {
    // Mechanism NÃO tem periodic() automático: atualize sensores/telemetria ANTES do scheduler.
    drivebase.periodic();
    elevator.periodic();
    Scheduler.getDefault().run();
  }

  @Override
  public void simulationInit() {
    simNotifier.setName("Simulation");
    simNotifier.startPeriodic(getPeriod());
    swerveSimNotifier.setName("Swerve Simulation");
    swerveSimNotifier.startPeriodic(DrivebaseConstants.SIM_PERIOD.in(Seconds));
  }

  private void updateSimulation() {
    // Subsystems novos: chame o simulationPeriodic() deles aqui.
    elevator.simulationPeriodic();
  }
}
