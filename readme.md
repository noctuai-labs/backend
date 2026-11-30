### Docker database
```docker run --name nct-standalone-integrator -p 5432:5432 -e POSTGRES_USER=pgadmin -e POSTGRES_PASSWORD=REPLACE_ME -e POSTGRES_DB=nctintegration -d postgres```

### Running application
```./gradlew integration:standalone:webapp:bootRun``` \
Swagger: http://localhost:8080/swagger-ui/index.html
OpenAPI definition: http://localhost:8080/v3/api-docs.yaml


### Helm installation: 
- create namespace (if not exists): `kubectl create namespace integration`
- create regcred secret (if not exists)
- create postgresql secrets (if not exists), **fill passwords**:
```
kubectl create secret generic nct-postgresql-secret \
--type=Opaque -n integration \
--from-literal='postgres-password=' \
--from-literal='flyway-password=' \
--from-literal='app-password='
```
- deploy helm: \
`helm dep up ./integration/standalone/helm` \
`helm upgrade -i nct-standalone-integration -n integration ./integration/standalone/helm`

To override application versions use command (replace X.Y.Z with correct numbers or tag):
```
helm upgrade -i nct-standalone-integration -n integration ./integration/standalone/helm \
--set integrator.version=X.Y.Z \
--set frontend.version=X.Y.Z
```

current versions:
`kubectl -n integration get deployment -o=jsonpath='{@.items[*].spec.template.spec.containers[0].image}'`


### Helm uninstall: 
- Remove deployments and services: \
`helm uninstall -n integration nct-standalone-integration`
- Persistent volume have to be deleted separately (it will remove all data): \
`kubectl delete pvc -n integration data-postgresql-0`


### VPAMock
VPAMock allows to simulate alive vpa box - it sends 500 heartbeats with 1 s delay.
```shell
kubectl run -n standalone-integration \
--image registry.noctuai.com/nct/nct-vpamock:1.0.3 \
--overrides='{"spec": { "imagePullSecrets": [{"name": "regcred"}] } }' \
-i -t --rm \
vpamock 
```

## License

The project code is available for research and commercial use under the [GNU Affero General Public License version 3 only](LICENSE) (`AGPL-3.0-only`). We also offer a separate Enterprise license for use of our code on proprietary terms. Third-party components retain their respective licenses.
