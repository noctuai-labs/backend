### Run
Put license file to directory `integration/standalone/docker/license` \
Path to file should look like: (`integration/standalone/docker/license/license.nct`)

Copy `.env.example` to `.env` in this directory and fill in the local values before starting Docker Compose. 

From main directory: \
`docker-compose -f integration/standalone/docker/docker-compose.yml up -d`

#### Local MQTT (before running docker compose)
Running MQTT Broker in local docker: \
`docker run -d -p 1883:1883 --name nct-mosquitto --network=docker_nct-standalone-network registry.noctuai.com/nct/nct-mosquitto:1.0.0`

Change `MQTT_SERVER` in .env file to `nct-mosquitto`: \
`MQTT_SERVER: tcp://nct-mosquitto:1883`

## License

Project code is available under [AGPL-3.0-only](../../../LICENSE). A separate Enterprise license is available for proprietary use of our code.
