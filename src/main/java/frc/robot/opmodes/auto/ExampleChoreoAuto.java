package frc.robot.opmodes.auto;

import static org.wpilib.units.Units.Seconds;

import choreo.Choreo;
import choreo.trajectory.SwerveSample;
import choreo.trajectory.Trajectory;
import frc.robot.Robot;
import frc.robot.util.AllianceUtil;
import org.wpilib.command3.Command;
import org.wpilib.command3.button.RobotModeTriggers;
import org.wpilib.opmode.Autonomous;
import org.wpilib.opmode.OpMode;

/**
 * Exemplo de autônomo com trajetórias do Choreo (src/main/deploy/choreo): vai, espera e volta.
 *
 * <p>Como no PathPlanner, cada "bloco" vira uma linha:
 *
 * <ul>
 *   <li>bloco de path ............ coroutine.await(robot.drivebase.followTrajectory(traj));
 *   <li>Named Command ............ coroutine.await(command);
 *   <li>Wait ..................... coroutine.wait(Seconds.of(x));
 *   <li>Parallel (espera todos) .. coroutine.awaitAll(a, b);
 *   <li>Deadline / Race .......... coroutine.awaitAny(a, b);
 * </ul>
 *
 * REGRA: em await/awaitAll só use comandos que TERMINAM sozinhos (goToHeight, não holdHeight), e
 * dois comandos que usam o MESMO subsystem não podem rodar juntos.
 */
@Autonomous(name = "Example Choreo")
public class ExampleChoreoAuto implements OpMode {

  public ExampleChoreoAuto(Robot robot) {
    // Carrega as trajetórias UMA vez, quando o opmode é escolhido (ler arquivo é lento).
    Trajectory<SwerveSample> out = loadTrajectory("exampleOut");
    Trajectory<SwerveSample> back = loadTrajectory("exampleBack");

    Command routine =
        Command.noRequirements(coroutine -> {
              // A odometria passa a valer o começo da primeira trajetória.
              out.getInitialPose(AllianceUtil.isRed()).ifPresent(robot.drivebase::resetOdometry);

              coroutine.await(robot.drivebase.followTrajectory(out));
              coroutine.wait(Seconds.of(0.5));
              coroutine.await(robot.drivebase.followTrajectory(back));
            })
            .named("Example Choreo");

    // Começa quando o autônomo é habilitado e é cortada quando ele acaba.
    RobotModeTriggers.autonomous().whileTrue(routine);
  }

  /** Lê deploy/choreo/NAME.traj (o nome é igual ao do Choreo, com maiúsculas e minúsculas!). */
  static Trajectory<SwerveSample> loadTrajectory(String name) {
    return Choreo.<SwerveSample>loadTrajectory(name)
        .orElseThrow(() -> new IllegalStateException("Missing deploy/choreo/" + name + ".traj"));
  }
}
