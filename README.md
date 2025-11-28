# 인터넷프로그래밍특론 12주차~13주차 과제 보고서

## 기본 구조 테스트 결과
### 기본 구조
기본 구조는 여러 개의 요청 처리 워커 스레드가 포함된 서버 프로세스에서, 요청 처리 프로세스들이 동시에 I/O를 수행하는 상황을 시뮬레이션한다. 1개의 프로세스 내에 공유 DB와 공유 캐시가 1개씩 존재한다. 50개의 워커 스레드가 동시에 500번씩 프로세스 내 공유 DB, 캐시에 저장된 조회수를 업데이트한다. 스레드는 캐시에 저장된 값을 읽고(만약 캐시에 값이 없다면 DB의 값을 가져오거나 DB값도 존재하지 않는다면 초기값 0을 읽는다), 그 값에 1을 더한 값을 DB에 쓴다. 그리고 DB에 저장된 조회수를 캐시에 저장한다.

### 테스트 결과
```
java -cp out com.example.cachedb.Simulation 50 500
[RUN] threads=50, iterationsPerThread=500, totalExpected=25000
[WARN] Mismatch observed! db=7 cache=2 (lastReturn=2)
[WARN] Mismatch observed! db=2 cache=4 (lastReturn=4)
[WARN] Mismatch observed! db=1 cache=6 (lastReturn=6)
[WARN] Mismatch observed! db=1 cache=4 (lastReturn=4)
[WARN] Mismatch observed! db=2 cache=1 (lastReturn=1)
[WARN] Mismatch observed! db=1 cache=9 (lastReturn=9)
[WARN] Mismatch observed! db=1 cache=7 (lastReturn=7)
[WARN] Mismatch observed! db=5 cache=6 (lastReturn=6)
[WARN] Mismatch observed! db=2 cache=4 (lastReturn=4)
[WARN] Mismatch observed! db=1 cache=5 (lastReturn=5)
[WARN] Mismatch observed! db=7 cache=2 (lastReturn=2)
[WARN] Mismatch observed! db=2 cache=5 (lastReturn=5)
[WARN] Mismatch observed! db=2 cache=1 (lastReturn=1)
[WARN] Mismatch observed! db=2 cache=1 (lastReturn=1)
[WARN] Mismatch observed! db=3 cache=4 (lastReturn=4)
[WARN] Mismatch observed! db=2 cache=1 (lastReturn=1)
[WARN] Mismatch observed! db=3 cache=4 (lastReturn=4)
[WARN] Mismatch observed! db=2 cache=1 (lastReturn=1)
[WARN] Mismatch observed! db=4 cache=2 (lastReturn=2)
[WARN] Mismatch observed! db=1 cache=5 (lastReturn=5)
[WARN] Mismatch observed! db=1 cache=3 (lastReturn=3)
[WARN] Mismatch observed! db=3 cache=2 (lastReturn=2)
[WARN] Mismatch observed! db=1 cache=2 (lastReturn=2)
...
[WARN] Mismatch observed! db=9 cache=7 (lastReturn=7)
[WARN] Mismatch observed! db=7 cache=8 (lastReturn=8)
[WARN] Mismatch observed! db=10 cache=7 (lastReturn=8)
[WARN] Mismatch observed! db=10 cache=7 (lastReturn=7)
[WARN] Mismatch observed! db=12 cache=9 (lastReturn=9)
[WARN] Mismatch observed! db=8 cache=7 (lastReturn=7)
[WARN] Mismatch observed! db=9 cache=7 (lastReturn=7)
[WARN] Mismatch observed! db=10 cache=9 (lastReturn=9)
[WARN] Mismatch observed! db=12 cache=9 (lastReturn=9)
[WARN] Mismatch observed! db=10 cache=12 (lastReturn=12)
[WARN] Mismatch observed! db=10 cache=13 (lastReturn=18)
[WARN] Mismatch observed! db=11 cache=13 (lastReturn=12)
[WARN] Mismatch observed! db=12 cache=11 (lastReturn=11)
[WARN] Mismatch observed! db=11 cache=13 (lastReturn=13)
[WARN] Mismatch observed! db=13 cache=12 (lastReturn=12)
[WARN] Mismatch observed! db=12 cache=11 (lastReturn=11)
[WARN] Mismatch observed! db=12 cache=11 (lastReturn=11)
[WARN] Mismatch observed! db=9 cache=13 (lastReturn=15)
[WARN] Mismatch observed! db=13 cache=15 (lastReturn=15)
[WARN] Mismatch observed! db=13 cache=12 (lastReturn=12)
[WARN] Mismatch observed! db=12 cache=14 (lastReturn=14)
[WARN] Mismatch observed! db=11 cache=14 (lastReturn=14)
[WARN] Mismatch observed! db=12 cache=13 (lastReturn=13)
[WARN] Mismatch observed! db=15 cache=12 (lastReturn=12)
[WARN] Mismatch observed! db=11 cache=13 (lastReturn=13)
[RESULT] expected=25000, db=505, cache=505, elapsedMs=2703
[SUMMARY] Inconsistency detected (as expected in naive version).
```
테스트 결과, DB와 캐시에 저장된 조회수는 같았지만, 예상 조회수(50 * 500 = 25,000)와는 일치하지 않았다. 두 가지의 문제가 발견되었다:
1. 조회수가 정확히 증가하지 않았다.
2. 프로그램 실행 도중 DB와 캐시에 저장된 조회수가 일치하지 않는 경우가 생겼다.

### 결과 분석
두 가지 문제-조회수 증가 누락, DB와 캐시 값 불일치-가 발생했다. 이러한 문제가 발생한 이유는 다음과 같다.

첫 번째, 어떤 스레드가 DB에 값을 저장하고 캐시에 값을 저장하기 전에 잠깐 멈추면 DB의 값과 캐시의 값이 일치하지 않게 된다. 이 순간 DB에는 새롭게 갱신된 값이 저장돼있고, 캐시에는 이전 값이 저장돼있다. 따라서 DB의 값이 캐시의 값보다 커진다. 예를 들어, 어떤 스레드 1이 캐시에서 조회수 5를 읽고 여기에 더한 값인 6을 DB에 기록한 후 잠시 멈춘다. 이때 다른 스레드들이 실행되며 DB와 캐시의 값이 10까지 증가한다. 다시 스레드 1이 조회수 6을 캐시에 기록하면 DB에는 조회수 10이 저장돼 있지만 캐시에는 조회수 6이 저장된다.

두 번째, 스레드 1이 캐시에서 조회수를 읽고 그것에 1을 더한 후 잠시 멈춘 상태에서, 다른 스레드들이 실행돼 DB와 캐시에 저장된 조회수 값이 증가하고, 스레드 1이 조회수를 DB·캐시에 쓰면 DB와 캐시에 저장된 값이 업데이트 이전 값으로 변경된다. 예를 들어, 스레드 1이 캐시에서 조회수 5를 읽었고 여기에 1을 더해 6을 계산하고, 다른 스레드들이 실행돼 DB와 캐시의 값이 10까지 증가한 상태에서 스레드 1이 자신이 계산한 값인 6을 DB와 캐시에 기록하면 DB·캐시에 기록된 값이 6이 된다.

공통적으로 읽기/쓰기 시점 불일치로 발생한 문제였다.

## 개선 구조 테스트
### 개선 구조
같은 게시글 ID에 대해 캐시 값 읽기 -> 새로운 값 계산 -> DB에 값 쓰기 과정 락을 적용해 기존 구조를 개선했다. 한 스레드가 게시글에 연산을 수행 중일 때, 같은 게시글 ID에 연산을 수행하려는 다른 스레드는 락이 풀릴 때까지 대기한다. 이를 통해 연산 중간에 다른 스레드의 연산이 개입되어 연산 도중 값이 변경되는 경우가 사라져 경쟁조건이 완화됐다. 하지만 한 번에 하나의 스레드만 연산이 가능해 실행 시간이 늘어났다.

### 테스트 결과
```
java -cp out com.example.cachedb.locked.SimulationLocked 50 500
[RUN-LOCKED] threads=50, iterationsPerThread=500, totalExpected=25000
[RESULT-LOCKED] expected=25000, db=25000, cache=25000, elapsedMs=132483
[SUMMARY-LOCKED] Counts match as expected with per-key lock.
```

## 테스트 방법
컴파일: 프로젝트 루트에서 `javac -d out $(find src -name '*.java')`
기본 구조 실행: 프로젝트 루트에서 `java -cp out com.example.cachedb.Simulation 50 500`
개선 구조 실행: 프로젝트 루트에서 `java -cp out com.example.cachedb.locked.SimulationLocked 50 500`