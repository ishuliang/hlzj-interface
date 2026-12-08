FROM docker.m.daocloud.io/openjdk:8-jdk-slim
WORKDIR /app
ENV TZ=Asia/Shanghai PROFILE=shijitan-dev
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone
COPY target/hems-interface-0.0.1-SNAPSHOT.jar /app/hems-interface.jar
EXPOSE 10004
ENTRYPOINT ["sh", "-c", "exec java -jar /app/hems-interface.jar --spring.profiles.active=\"${SPRING_PROFILES_ACTIVE:-$PROFILE}\" \"$@\"", "--"]
