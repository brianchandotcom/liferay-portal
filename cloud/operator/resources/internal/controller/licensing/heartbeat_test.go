package licensing

import (
	"context"
	"testing"
	"time"

	licensingv1alpha1 "github.com/liferay/liferay-portal/cloud/operator/api/licensing/v1alpha1"
	metav1 "k8s.io/apimachinery/pkg/apis/meta/v1"
	types "k8s.io/apimachinery/pkg/types"
)

func TestWriteHeartbeatsRefreshesRecentHeartbeat(t *testing.T) {
	lastHeartbeatTime := metav1.NewTime(time.Now().Add(-time.Minute))

	liferayEnvironment := pendingEnvironment()

	liferayEnvironment.Status.LastHeartbeatTime = &lastHeartbeatTime

	liferayEnvironmentReconciler := &LiferayEnvironmentReconciler{
		Client: newFakeClient(t, liferayEnvironment),
	}

	notBefore := time.Now()

	liferayEnvironmentReconciler.writeHeartbeats(context.Background())

	liferayEnvironment = &licensingv1alpha1.LiferayEnvironment{}

	if error := liferayEnvironmentReconciler.Get(
		context.Background(), types.NamespacedName{
			Name:      "dev",
			Namespace: "liferay-dev",
		}, liferayEnvironment); error != nil {
		t.Fatalf("Unable to read the environment: %v", error)
	}

	if liferayEnvironment.Status.ContractVersion != contractVersion {
		t.Errorf(
			"Status.ContractVersion = %d, want %d",
			liferayEnvironment.Status.ContractVersion, contractVersion,
		)
	}

	if liferayEnvironment.Status.LastHeartbeatTime == nil ||
		liferayEnvironment.Status.LastHeartbeatTime.Time.Before(notBefore.Truncate(time.Second)) {

		t.Errorf(
			"Status.LastHeartbeatTime = %v, want no earlier than the write at %s",
			liferayEnvironment.Status.LastHeartbeatTime, notBefore.Format(time.RFC3339),
		)
	}
}
