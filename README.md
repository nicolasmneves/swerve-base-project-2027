# frc-codigo-padrao — branch `intake`

Código padrão para **SystemCore** (WPILib 2027, Commands v3). Base + **intake de rolete com sensor de peça**.

## Intake (`subsystems/IntakeSubsystem.java`, `constants/IntakeConstants.java`)

Rolete em **tensão** (malha aberta) + sensor digital (beam break). Padrão: 1 NEO 550 (SPARK MAX, ID 12), 3:1, sensor na porta 0.

- `collect()`: gira para dentro até o sensor ver a peça e **termina**.
- `feed()`: empurra a peça para frente (para o shooter) até o sensor parar de vê-la, +0,2 s, e **termina**.
- `eject()`: gira para fora enquanto segurar.
- `hasPiece()` e o Trigger `hasPiece` (o controle vibra quando a peça entra, com `ControllerUtil.rumble`).
- `SENSOR_VALUE_WITH_PIECE`: troque se o seu sensor for ao contrário.
- Comando padrão: rolete parado.
- **Botões:** RB = coletar (soltar cancela), LT = ejetar.
- **Simulação:** não existe peça; o sensor "vê" uma peça depois de 0,6 s girando para dentro e "perde" depois de 0,3 s girando com peça.

## O que tem em TODAS as branches (base)

| Parte | Onde |
|---|---|
| Swerve (YAGSL + YAMS) + odometria | `subsystems/SwerveSubsystem.java` + JSON em `src/main/deploy/swerve/base` |
| Teleop "Main Teleop" (pilotagem, o antigo `configureBindings`) | `opmodes/teleop/MainTeleop.java` |
| Autônomo de exemplo com Choreo | `opmodes/auto/ExampleChoreoAuto.java` + `src/main/deploy/choreo` |
| Constantes (com unidades) | `constants/Constants.java` (`OperatorConstants`, `DrivebaseConstants`) e `constants/<Subsystem>Constants.java` |

**SwerveSubsystem** (`robot.drivebase`): `driveFieldOriented`, `stop`, `lock` (rodas em X), `zeroGyro`, `driveToPose(pose)` (linha reta, termina ao chegar), `followTrajectory(trajetória do Choreo)` (feedforward do Choreo + PID de correção), `resetOdometry`, `getPose`.

**Controle (porta 0, `robot.driverController`):** analógico esquerdo anda, analógico direito aponta para onde a frente do robô olha (`HEADING_MODE = true` em `OperatorConstants`; com `false` ele gira), **LB** trava em X, **Menu** zera o gyro.

## Robô novo: o que trocar

1. **Swerve:** os JSON de `src/main/deploy/swerve/base` (IDs, CANcoders, offsets, redução, PIDs). `pidfproperties.json` é do robô de verdade; `pidfproperties_sim.json` é só da simulação.
2. **Choreo:** abra `src/main/deploy/choreo/robo2027.chor` no app Choreo 2027 e ajuste o *Robot Config* (massa, redução, roda, módulos). O nome da trajetória no código tem que ser **igual** ao do Choreo (maiúsculas contam no robô).
3. **Subsystems:** IDs, reduções, massas e alturas/ângulos/velocidades em `constants/<Subsystem>Constants.java`. Depois faça o SysId (opmodes "... SysId") para achar kS/kG/kV.
4. **Número da equipe:** `.wpilib/wpilib_preferences.json`.

## Montando um autônomo (igual ao PathPlanner, mas em código)

| PathPlanner | Aqui (Commands v3) |
|---|---|
| bloco de Path | `coroutine.await(robot.drivebase.followTrajectory(traj));` |
| Named Command | `coroutine.await(command);` |
| Wait | `coroutine.wait(Seconds.of(0.5));` |
| Parallel Group | `coroutine.awaitAll(a, b);` |
| Deadline / Race Group | `coroutine.awaitAny(a, b);` |
| AutoChooser | cada `@Autonomous` aparece na Driver Station |

Regras: em `await`/`awaitAll` use comandos que **terminam** (`goToHeight`, `goToAngle`, `spinUp`, `collect`, `feed`), não os que seguram (`holdHeight`, `holdAngle`, `spin`). Dois comandos que usam o **mesmo subsystem** não rodam juntos. Dentro de `c -> { ... }` use o `c`, não a coroutine de fora.

## Juntando subsystems (o robô do ano tem elevador E intake, por exemplo)

Cada branch é `main` + **um** subsystem. Para juntar:

```powershell
git checkout -b robot-2028 elevator
git merge intake
```

Cada subsystem tem as constantes no **próprio arquivo** (`constants/ElevatorConstants.java`, ...), então o `Constants.java` é igual em todas as branches. Os únicos arquivos que as duas branches mudam são `Robot.java` e `MainTeleop.java`, e o `.gitattributes` manda o Git **manter as linhas dos dois lados** neles sozinho. Na prática só o `README.md` dá conflito (escolha qualquer lado). Depois do merge, rode `./gradlew build` para conferir que compila.

Os botões e IDs das branches foram escolhidos para **não** se repetir:

| Branch | Campo no Robot | Botões | IDs CAN |
|---|---|---|---|
| main | `drivebase` | analógicos, LB, Menu | swerve: ver JSON |
| elevator | `elevator` | Y / B / A | 10 |
| arm | `arm` | direcional cima / baixo / direita | 11 |
| intake | `intake` | RB, LT | 12 (sensor: porta 0) |
| shooter | `shooter` | RT, X | 13 |

## Rodando

- **Simulação:** WPILib VS Code → *Simulate Robot Code*; na Driver Station escolha o opmode.
- **Robô:** *Deploy Robot Code* (SystemCore).

Feito com WPILib 2027 (alpha), Commands v3, YAMS, YAGSL e ChoreoLib 2027 (só o núcleo: o comando que segue a trajetória é nosso, em `SwerveSubsystem.followTrajectory`).
