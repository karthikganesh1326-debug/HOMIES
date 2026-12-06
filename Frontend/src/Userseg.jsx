import React, { useEffect, useState } from 'react'
import Profiletemplate from './Profilesugtemplate'
import { getCurrentUser } from './services/api'

function Userseg() {
  const [profile, setprofile] = useState(null)

  useEffect(() => {
    let active = true
    let requestVersion = 0

    const loadCurrentProfile = () => {
      const version = ++requestVersion
      if (!localStorage.getItem('token')) {
        setprofile(null)
        return
      }

      getCurrentUser()
        .then(user => {
          if (active && version === requestVersion) setprofile(user)
        })
        .catch(error => {
          if (active && version === requestVersion) {
            setprofile(null)
            console.error(error)
          }
        })
    }

    loadCurrentProfile()
    window.addEventListener('homie:auth-changed', loadCurrentProfile)
    window.addEventListener('homie:profile-changed', loadCurrentProfile)
    return () => {
      active = false
      window.removeEventListener('homie:auth-changed', loadCurrentProfile)
      window.removeEventListener('homie:profile-changed', loadCurrentProfile)
    }
  }, [])

  return <div>{profile && <Profiletemplate key={profile.id} profile={profile} />}</div>
}

export default Userseg
