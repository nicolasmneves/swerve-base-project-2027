package frc.robot.constants;

import static org.wpilib.units.Units.Centimeters;
import static org.wpilib.units.Units.Degrees;
import static org.wpilib.units.Units.Milliseconds;

import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;
import org.wpilib.units.measure.Time;

/**
 * Constantes do robô. Usamos a biblioteca de UNIDADES (Meters.of(1.2)) em vez de double solto: o
 * compilador não deixa passar polegadas onde se esperava metros.
 *
 * <p>Os IDs, reduções e PIDs dos MÓDULOS do swerve NÃO ficam aqui: ficam nos JSON de
 * src/main/deploy/swerve/base (padrão do YAGSL). Cada mecanismo tem o próprio arquivo
 * (ElevatorConstants, ArmConstants, ...).
 */
public final class Constants {
  private Constants() {}

  public static final class OperatorConstants {
    public static final int DRIVER_CONTROLLER_PORT = 0;

    public static final double DEADBAND = 0.05;
    public static final double TRANSLATION_SCALE = 0.8; // 1.0 = velocidade máxima
    public static final double ROTATION_SCALE = 0.8;

    /**
     * false = analógico direito X GIRA o robô (velocidade angular). true = o analógico direito
     * APONTA para onde a frente do robô deve olhar (modo direção / heading).
     */
    public static final boolean HEADING_MODE = true;
  }

  public static final class DrivebaseConstants {
    /** O swerve simula a cada 1 ms (os controladores de verdade fecham o PID a cada 1 ms). */
    public static final Time SIM_PERIOD = Milliseconds.of(1);

    /** Onde o robô começa na simulação. */
    public static final Pose2d SIM_STARTING_POSE = new Pose2d(3, 3, Rotation2d.ZERO);

    // ---- driveToPose(pose): vai em linha reta até uma pose ----
    public static final double DRIVE_TO_POSE_TRANSLATION_KP = 4.0; // (m/s) por metro de erro
    public static final double DRIVE_TO_POSE_ROTATION_KP = 6.0; // (rad/s) por radiano de erro
    public static final Distance POSITION_TOLERANCE = Centimeters.of(5);
    public static final Angle ANGLE_TOLERANCE = Degrees.of(5);

    // ---- followTrajectory(Choreo): correção do erro em cima do planejado ----
    public static final double TRAJECTORY_TRANSLATION_KP = 5.0;
    public static final double TRAJECTORY_ROTATION_KP = 5.0;
  }
}
