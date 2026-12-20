#  Android-HPESpoofer

## 왜 이 모듈을 만들었냐?
학교 크롬북으로 트릭컬하려는데 어느 순간부터 키보드, 마우스가 작동하지 않음. 
PC클 출시 후 HPE로 스푸핑했는데, nosuchmethoderror로 크래시 발생함.
모듈 제작해서 120FPS, 키맵핑, 마우스 조작이 가능하게 되었음.

## 어떻게 쓰냐?
LSPosed(Xposed) 모듈임. 릴리즈에서 APK 받아서 설치하고,
LSPosed에서 모듈 켠 다음 범위(scope)에 타겟 앱 체크하고 앱 강제 종료 후 실행

## 꼭 크롬북 ARCVM만 됨?
ㄴㄴ, 폰에서도 잘 쓰고 있음.

## Magisk/Zygisk 모듈은?
`main` 브랜치(v1.x)에 있음.
